package dev.nandi0813.practice.manager.matchhistory;

import dev.nandi0813.api.Event.Match.MatchEndEvent;
import dev.nandi0813.practice.ZonePractice;
import dev.nandi0813.practice.manager.backend.MysqlManager;
import dev.nandi0813.practice.manager.fight.match.Round;
import dev.nandi0813.practice.manager.fight.match.type.duel.Duel;
import dev.nandi0813.practice.manager.fight.util.Stats.Statistic;
import dev.nandi0813.practice.util.Common;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;

/**
 * Central manager for match history.
 * <p>
 * Storage strategy:
 *   1. YAML files  — always used (match-history/<uuid>.yml), same pattern as profiles/.
 *   2. MySQL        — also used when connected; logic lives in MysqlManager.
 * <p>
 * Both reads and writes are async. An in-memory cache avoids repeated disk access.
 */
public class MatchHistoryManager implements Listener {

    private static MatchHistoryManager instance;

    public static MatchHistoryManager getInstance() {
        if (instance == null) instance = new MatchHistoryManager();
        return instance;
    }

    private static final int MAX_HISTORY = 5;

    /** In-memory cache: player UUID → last MAX_HISTORY entries, newest-first. */
    private final Map<UUID, MatchHistory> matchHistories = new ConcurrentHashMap<>();

    /**
     * Returns the cached per-player {@link MatchHistory}, creating one on demand.
     * Analogous to {@code ProfileManager#getProfile(UUID)}.
     */
    public MatchHistory getMatchHistory(UUID uuid) {
        return matchHistories.computeIfAbsent(uuid, MatchHistory::new);
    }

    private MatchHistoryManager() {
        Bukkit.getPluginManager().registerEvents(this, ZonePractice.getInstance());
    }

    /**
     * Records a completed 1v1 duel match for both participants asynchronously.
     * Always writes to YAML; also writes to MySQL when connected (via MysqlManager).
     */
    public void saveMatchAsync(
            UUID playerUuid,
            UUID opponentUuid,
            String playerName,
            String opponentName,
            String kitName,
            String arenaName,
            int playerScore,
            int opponentScore,
            double playerFinalHealth,
            double opponentFinalHealth,
            UUID winnerUuid,
            int matchDuration) {

        long now = System.currentTimeMillis();

        CompletableFuture.runAsync(() -> {
            MatchHistoryEntry playerPov = new MatchHistoryEntry(
                    -1,
                    playerUuid,
                    opponentUuid,
                    playerName,
                    opponentName,
                    kitName,
                    arenaName,
                    playerScore,
                    opponentScore,
                    playerFinalHealth,
                    opponentFinalHealth,
                    winnerUuid,
                    matchDuration,
                    now);

            MatchHistoryEntry opponentPov = new MatchHistoryEntry(
                    -1,
                    opponentUuid,
                    playerUuid,
                    opponentName,
                    playerName,
                    kitName,
                    arenaName,
                    opponentScore,
                    playerScore,
                    opponentFinalHealth,
                    playerFinalHealth,
                    winnerUuid,
                    matchDuration,
                    now);

            // Load the stored history first, or the new match would hide it until the next restart.
            loadIfEmpty(playerUuid);
            loadIfEmpty(opponentUuid);

            int assignedId = saveToYaml(playerUuid, playerPov);
            saveToYaml(opponentUuid, opponentPov);

            // Build final entries with real id for cache
            MatchHistoryEntry finalPlayerPov = new MatchHistoryEntry(
                    assignedId,
                    playerUuid,
                    opponentUuid,
                    playerName,
                    opponentName,
                    kitName,
                    arenaName,
                    playerScore,
                    opponentScore,
                    playerFinalHealth,
                    opponentFinalHealth,
                    winnerUuid,
                    matchDuration,
                    now);

            MatchHistoryEntry finalOpponentPov = new MatchHistoryEntry(
                    assignedId,
                    opponentUuid,
                    playerUuid,
                    opponentName,
                    playerName,
                    kitName,
                    arenaName,
                    opponentScore,
                    playerScore,
                    opponentFinalHealth,
                    playerFinalHealth,
                    winnerUuid,
                    matchDuration,
                    now);

            getMatchHistory(playerUuid).add(finalPlayerPov);
            getMatchHistory(opponentUuid).add(finalOpponentPov);

            if (MysqlManager.isConnected(false)) {
                MysqlManager.saveMatchHistoryAsync(
                        playerUuid,
                        opponentUuid,
                        playerName,
                        opponentName,
                        kitName,
                        arenaName,
                        playerScore,
                        opponentScore,
                        playerFinalHealth,
                        opponentFinalHealth,
                        winnerUuid,
                        matchDuration,
                        now);
            }
        });
    }

    /**
     * Loads history for a player asynchronously.
     * Returns from cache if available; otherwise reads YAML (and MySQL as fallback if YAML empty).
     */
    public CompletableFuture<List<MatchHistoryEntry>> loadHistoryAsync(UUID playerUuid) {
        MatchHistory history = matchHistories.get(playerUuid);
        if (history != null && !history.getMatches().isEmpty()) {
            return CompletableFuture.completedFuture(new ArrayList<>(history.getMatches()));
        }

        return CompletableFuture.supplyAsync(() -> loadIfEmpty(playerUuid));
    }

    private List<MatchHistoryEntry> loadIfEmpty(UUID playerUuid) {
        MatchHistory history = getMatchHistory(playerUuid);
        if (history.getMatches().isEmpty() && history.load().isEmpty() && MysqlManager.isConnected(false)) {
            history.getMatches().addAll(MysqlManager.loadMatchHistorySync(playerUuid, MAX_HISTORY));
        }
        return new ArrayList<>(history.getMatches());
    }

    private int saveToYaml(UUID uuid, MatchHistoryEntry entry) {
        try {
            return getMatchHistory(uuid).getFile().saveMatch(entry);
        } catch (Exception e) {
            Common.sendConsoleMMMessage("<red>[MatchHistory] YAML save error for " + uuid + ": " + e.getMessage());
            return -1;
        }
    }

    @EventHandler(priority = EventPriority.LOW)
    public void onMatchEnd(MatchEndEvent e) {
        if (!(e.getMatch() instanceof Duel duel) || !duel.isStatsEnabled()) {
            return;
        }

        Player player1 = duel.getPlayer1();
        Player player2 = duel.getPlayer2();
        if (player1 == null || player2 == null) {
            return;
        }

        Round lastRound = duel.getCurrentRound();
        Map<UUID, Statistic> stats = lastRound.getStatistics();

        Statistic stat1 = stats.get(player1.getUniqueId());
        Statistic stat2 = stats.get(player2.getUniqueId());

        double p1Health = (stat1 != null && stat1.isSet())
                ? stat1.getEndHeart()
                : (player1.isOnline() ? player1.getHealth() : 0.0);

        double p2Health = (stat2 != null && stat2.isSet())
                ? stat2.getEndHeart()
                : (player2.isOnline() ? player2.getHealth() : 0.0);

        UUID winnerUuid = duel.getMatchWinner() != null ? duel.getMatchWinner().getUniqueId() : null;

        MatchHistoryManager.getInstance()
                .saveMatchAsync(
                        player1.getUniqueId(),
                        player2.getUniqueId(),
                        player1.getName(),
                        player2.getName(),
                        duel.getLadder().getName(),
                        duel.getArena().getName(),
                        duel.getWonRounds(player1),
                        duel.getWonRounds(player2),
                        p1Health,
                        p2Health,
                        winnerUuid,
                        duel.getDuration());
    }
}
