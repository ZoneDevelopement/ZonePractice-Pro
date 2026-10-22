package dev.nandi0813.practice.manager.fight.match.type.bot;

import static dev.nandi0813.practice.util.PermanentConfig.FIGHT_ENTITY;

import dev.nandi0813.api.Event.Match.MatchStartEvent;
import dev.nandi0813.api.Event.Spectate.End.MatchSpectateEndEvent;
import dev.nandi0813.api.Event.Spectate.Start.MatchSpectateStartEvent;
import dev.nandi0813.api.Interface.BotFightView;
import dev.nandi0813.api.Interface.BotOpponent;
import dev.nandi0813.api.Interface.BotOptions;
import dev.nandi0813.api.Interface.BotProvider;
import dev.nandi0813.api.Interface.BotSetup;
import dev.nandi0813.practice.ZonePractice;
import dev.nandi0813.practice.listener.StatisticListener;
import dev.nandi0813.practice.manager.arena.ArenaManager;
import dev.nandi0813.practice.manager.arena.arenas.Arena;
import dev.nandi0813.practice.manager.arena.arenas.ArenaCopy;
import dev.nandi0813.practice.manager.arena.arenas.interfaces.NormalArena;
import dev.nandi0813.practice.manager.backend.LanguageManager;
import dev.nandi0813.practice.manager.bot.BotIdentity;
import dev.nandi0813.practice.manager.bot.BotManager;
import dev.nandi0813.practice.manager.bot.BotPracticeResult;
import dev.nandi0813.practice.manager.fight.match.Match;
import dev.nandi0813.practice.manager.fight.match.MatchManager;
import dev.nandi0813.practice.manager.fight.match.enums.MatchStatus;
import dev.nandi0813.practice.manager.fight.match.enums.MatchType;
import dev.nandi0813.practice.manager.fight.match.enums.RoundStatus;
import dev.nandi0813.practice.manager.fight.match.util.DeleteRunnable;
import dev.nandi0813.practice.manager.fight.match.util.KitUtil;
import dev.nandi0813.practice.manager.fight.util.BlockUtil;
import dev.nandi0813.practice.manager.fight.util.Stats.Statistic;
import dev.nandi0813.practice.manager.gui.guis.MatchStatsGui;
import dev.nandi0813.practice.manager.inventory.Inventory;
import dev.nandi0813.practice.manager.inventory.InventoryManager;
import dev.nandi0813.practice.manager.ladder.abstraction.normal.NormalLadder;
import dev.nandi0813.practice.manager.party.PartyManager;
import dev.nandi0813.practice.manager.profile.Profile;
import dev.nandi0813.practice.manager.profile.ProfileManager;
import dev.nandi0813.practice.manager.profile.enums.ProfileStatus;
import dev.nandi0813.practice.manager.spectator.SpectatorManager;
import dev.nandi0813.practice.util.Common;
import dev.nandi0813.practice.util.Cuboid;
import dev.nandi0813.practice.util.entityhider.PlayerHider;
import dev.nandi0813.practice.util.interfaces.Spectatable;
import dev.nandi0813.practice.util.playerutil.PlayerUtil;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.logging.Level;
import lombok.Getter;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.AbstractArrow;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.util.BoundingBox;

@Getter
public final class BotMatch extends Match {

    public enum State {
        RESERVED,
        SPAWNING,
        COUNTDOWN,
        LIVE,
        ROUND_END,
        RESETTING,
        FINISHING,
        CLOSED
    }

    private enum RoundOutcome {
        HUMAN_WIN,
        BOT_WIN,
        DRAW
    }

    private final BotManager manager;
    private final Player human;
    private final UUID humanId;
    private final UUID sessionId;
    private final BotProvider provider;
    private final BotOptions options;
    private final int startTimeoutTicks;
    private final int maxDurationSeconds;
    private final NormalLadder normalLadder;
    private State state = State.RESERVED;
    private long generation = 1;
    private BotIdentity.Token actorToken;
    private BotOpponent actor;
    private BotRound currentRound;
    private int humanWins;
    private int botWins;
    private int ownedTicks;
    private int reservedTick;
    private int countdownTicks;
    private int countdownSent = Integer.MIN_VALUE;
    private int roundLiveTicks;
    private int roundEndTicks;
    private boolean pendingHumanDeath;
    private boolean pendingBotDeath;
    private long pendingDeathGeneration = -1L;
    private int drawRounds;
    private int totalLiveTicks;
    private int humanHits;
    private int botHits;
    private double humanDamage;
    private double botDamage;
    private boolean startedLive;
    private BotPracticeResult.Reason terminalReason;
    private boolean spawnInProgress;
    private boolean cleanupInProgress;
    private boolean profileChangedToMatch;
    private boolean belowNameInitialized;
    private boolean quit;
    private BukkitTask ticker;
    private final FightView fightView = new FightView();
    private boolean statisticsExpiryScheduled;

    public BotMatch(
            BotManager manager,
            Player human,
            NormalLadder ladder,
            NormalArena arena,
            UUID sessionId,
            int winsNeeded,
            BotProvider provider,
            BotOptions options,
            int startTimeoutTicks,
            int maxDurationSeconds) {
        super(ladder, arena, List.of(human), winsNeeded, MatchType.BOT);
        this.manager = manager;
        this.human = human;
        this.humanId = human.getUniqueId();
        this.normalLadder = ladder;
        this.sessionId = sessionId;
        this.provider = provider;
        this.options = options;
        this.startTimeoutTicks = startTimeoutTicks;
        this.maxDurationSeconds = maxDurationSeconds;
    }

    @Override
    public void startMatch() {
        BotIdentity.requireMainThread();
        if (state != State.RESERVED || !manager.owns(this)) {
            close(false);
            return;
        }
        startNextRound();
        this.status = MatchStatus.START;
        MatchStartEvent event = new MatchStartEvent(this);
        Bukkit.getPluginManager().callEvent(event);
        if (event.isCancelled() || !manager.owns(this) || state != State.RESERVED) {
            close(false);
            return;
        }
        MatchManager matches = MatchManager.getInstance();
        matches.getMatches().put(id, this);
        for (Player player : players) matches.getPlayerMatches().put(player, this);
        if (!matches.getLiveMatches().contains(this)) matches.getLiveMatches().add(this);
        Profile profile = ProfileManager.getInstance().getProfile(human);
        if (profile == null) {
            close(false);
            return;
        }
        profileChangedToMatch = true;
        profile.setStatus(ProfileStatus.MATCH);
        if (!isOwned()) {
            close(false);
            return;
        }
        belowNameInitialized = true;
        addPlayerToBelowName(human);
        if (!isOwned()) {
            close(false);
            return;
        }
        PlayerUtil.setFightPlayerImmediately(human, ladder);
        if (!isOwned()) {
            close(false);
            return;
        }
        state = State.SPAWNING;
        reservedTick = ownedTicks;
        ticker = Bukkit.getScheduler().runTaskTimer(ZonePractice.getInstance(), this::run, 1L, 1L);
    }

    @Override
    public void startNextRound() {
        if (!isOwnedOrStarting()) return;
        currentRound = new BotRound(this, rounds.size() + 1);
        rounds.put(currentRound.getRoundNumber(), currentRound);
    }

    public void prepareRound(BotRound round) {
        BotIdentity.requireMainThread();
        if (round != currentRound || !isOwned() || state == State.FINISHING || state == State.CLOSED) return;
        if (!BotManager.isLegalSpawn(arena, arena.getPosition1())
                || !BotManager.isLegalSpawn(arena, arena.getPosition2())) {
            setupFailed("Arena spawn became illegal");
            return;
        }
        BotIdentity.Token newToken;
        try {
            newToken = BotIdentity.reserve(sessionId, UUID.randomUUID(), generation);
        } catch (RuntimeException failure) {
            setupFailed("Could not reserve bot identity", failure);
            return;
        }
        actorToken = newToken;
        spawnInProgress = true;
        BotOpponent spawned = null;
        try {
            Location humanSpawn = arena.getPosition1().clone();
            if (!human.teleport(humanSpawn) || !isOwned()) {
                if (isOwned()) setupFailed("Human teleport was cancelled");
                return;
            }
            PlayerUtil.setFightPlayerImmediately(human, ladder);
            if (!isOwned()) return;
            KitUtil.loadDefaultLadderKit(human, null, ladder);
            if (!isOwned()) return;
            human.addPotionEffects(ladder.getKitData().getEffects());
            if (!isOwned()) return;
            human.getInventory().setHeldItemSlot(0);
            if (!isOwned()) return;
            spawned = provider.spawn(newToken.playerId(), arena.getPosition2().clone(), options);
            if (spawned == null
                    || spawned.getPlayer() == null
                    || !newToken.playerId().equals(spawned.getPlayer().getUniqueId())
                    || Bukkit.getEntity(newToken.playerId()) != spawned.getPlayer()) {
                if (spawned != null) spawned.remove();
                spawned = null;
                setupFailed("Bot provider returned an invalid body");
                return;
            }
            manager.bodySpawned(newToken.playerId(), this);
            if (state == State.FINISHING || !isOwned()) {
                actor = spawned;
                return;
            }
            actor = spawned;
            Player body = actor.getPlayer();
            PlayerUtil.setFightPlayerImmediately(body, ladder);
            if (!isOwned()) return;
            KitUtil.loadDefaultLadderKit(body, null, ladder);
            if (!isOwned()) return;
            body.addPotionEffects(ladder.getKitData().getEffects());
            if (!isOwned()) return;
            body.getInventory().setHeldItemSlot(0);
            if (!isOwned()) return;
            actor.pause();
            if (!isOwned()) return;
            actor.show(human);
            if (!isOwned()) return;
            for (Player spectator : new ArrayList<>(spectators)) {
                if (!spectator.isOnline()
                        || spectator.getWorld() != body.getWorld()
                        || SpectatorManager.getInstance().getSpectators().get(spectator) != this) {
                    removeSpectator(spectator);
                    continue;
                }
                actor.show(spectator);
                if (!isOwned()) return;
                if (!spectators.contains(spectator)
                        || SpectatorManager.getInstance().getSpectators().get(spectator) != this) continue;
            }
            getGateController().prepare();
            boolean firstRound = round.getRoundNumber() == 1;
            countdownTicks =
                    Math.max(0, ladder.isMultiRoundStartCountdown() || firstRound ? ladder.getStartCountdown() : 0)
                            * 20;
            countdownSent = Integer.MIN_VALUE;
            state = State.COUNTDOWN;
            if (countdownTicks == 0) enterLive();
        } catch (RuntimeException | Error failure) {
            if (spawned == null && Bukkit.getEntity(newToken.playerId()) == null) releaseToken();
            setupFailed("Bot round setup failed", failure);
        } finally {
            spawnInProgress = false;
            if (state == State.FINISHING) {
                if (spawned != null) actor = spawned;
                retryClose();
            }
        }
    }

    private void enterLive() {
        if (!isOwned() || currentRound == null) return;
        getGateController().open();
        if (getGateController().isOpening()) return;
        state = State.LIVE;
        startedLive = true;
        status = MatchStatus.LIVE;
        currentRound.setRoundStatus(RoundStatus.LIVE);
        roundLiveTicks = 0;
        sendLanguage("LIVE", Map.of());
    }

    @Override
    public void run() {
        BotIdentity.requireMainThread();
        try {
            runOwnedTick();
        } catch (RuntimeException | LinkageError failure) {
            ZonePractice.getInstance().getLogger().log(Level.SEVERE, "Bot match tick failed.", failure);
            try {
                if (isOwned()) sendLanguage("FAILED", Map.of());
            } catch (RuntimeException | LinkageError messageFailure) {
                failure.addSuppressed(messageFailure);
            } finally {
                close(false, BotPracticeResult.Reason.PROVIDER_LOSS);
            }
        }
    }

    private void runOwnedTick() {
        if (state == State.FINISHING) {
            retryClose();
            return;
        }
        if (state == State.CLOSED || state == State.RESERVED) return;
        if (!validOwnedState()) {
            close(false, BotPracticeResult.Reason.PROVIDER_LOSS);
            return;
        }
        ownedTicks++;
        if (ownedTicks > maxDurationSeconds * 20) {
            try {
                sendLanguage("TIMEOUT", Map.of());
            } finally {
                close(false, BotPracticeResult.Reason.TIMEOUT);
            }
            return;
        }
        switch (state) {
            case SPAWNING -> {
                if (ownedTicks - reservedTick > startTimeoutTicks) {
                    try {
                        sendLanguage("TIMEOUT", Map.of());
                    } finally {
                        close(false, BotPracticeResult.Reason.TIMEOUT);
                    }
                    return;
                }
                currentRound.startRound();
            }
            case COUNTDOWN -> {
                if (actor == null) {
                    close(false, BotPracticeResult.Reason.PROVIDER_LOSS);
                    return;
                }
                actor.tick(fightView);
                if (countdownTicks > 0) {
                    countdownTicks--;
                    int seconds = (countdownTicks + 19) / 20;
                    if (seconds > 0 && seconds != countdownSent) {
                        countdownSent = seconds;
                        sendLanguage("COUNTDOWN", Map.of("%seconds%", String.valueOf(seconds)));
                        getGateController().refresh();
                    }
                }
                if (countdownTicks == 0) enterLive();
            }
            case LIVE -> {
                if (actor == null) {
                    close(false, BotPracticeResult.Reason.PROVIDER_LOSS);
                    return;
                }
                if (pendingDeathGeneration == generation && (pendingHumanDeath || pendingBotDeath)) actor.pause();
                else actor.tick(fightView);
                roundLiveTicks++;
                totalLiveTicks++;
                if (roundLiveTicks % 20 == 0) {
                    duration++;
                    currentRound.run();
                }
            }
            case ROUND_END -> {
                if (actor != null) actor.pause();
                if (--roundEndTicks <= 0) {
                    if (humanWins >= winsNeeded || botWins >= winsNeeded) {
                        close(
                                false,
                                humanWins >= winsNeeded
                                        ? BotPracticeResult.Reason.HUMAN_WIN
                                        : BotPracticeResult.Reason.BOT_WIN);
                    } else {
                        state = State.RESETTING;
                        resetForNextRound();
                    }
                }
            }
            case RESETTING -> resetForNextRound();
            default -> {}
        }
    }

    private boolean validOwnedState() {
        if (!isOwned() || !human.isOnline()) return false;
        Profile profile = ProfileManager.getInstance().getProfiles().get(humanId);
        if (profile == null
                || profile.getStatus() != ProfileStatus.MATCH
                || Bukkit.getWorld(arena.getCuboid().getWorld().getUID()) == null
                || normalLadder.isFrozen()
                || !normalLadder.isEnabled()
                || normalLadder.isBuild()) return false;
        Arena main = mainArena();
        if (main == null || !main.isEnabled() || main.isFrozen() || main.isBuild()) return false;
        if (!BotManager.isLegalSpawn(arena, arena.getPosition1())
                || !BotManager.isLegalSpawn(arena, arena.getPosition2())) return false;
        if (actor != null
                && (actorToken == null
                        || !actor.getPlayer().isValid()
                        || !BotIdentity.owns(actorToken)
                        || Bukkit.getEntity(actorToken.playerId()) != actor.getPlayer())) return false;
        return state == State.SPAWNING || actor != null;
    }

    private Arena mainArena() {
        return arena instanceof Arena value ? value : arena instanceof ArenaCopy copy ? copy.getMainArena() : null;
    }

    private void resetForNextRound() {
        if (!isOwned() || cleanupInProgress) return;
        cleanupInProgress = true;
        boolean failed = false;
        try {
            generation++;
            clearPendingDeaths();
            removeActorAndToken();
            getFightChange().rollbackOwnedChangesNow();
            if (!isOwned()) return;
            currentRound = new BotRound(this, rounds.size() + 1);
            rounds.put(currentRound.getRoundNumber(), currentRound);
            state = State.SPAWNING;
            reservedTick = ownedTicks;
        } catch (RuntimeException | Error failure) {
            ZonePractice.getInstance()
                    .getLogger()
                    .log(Level.SEVERE, "Bot round reset failed; retaining arena lease.", failure);
            failed = true;
        } finally {
            cleanupInProgress = false;
            if (state == State.FINISHING) retryClose();
        }
        if (failed) close(false, BotPracticeResult.Reason.PROVIDER_LOSS);
    }

    public boolean finishRound(boolean humanWon) {
        return finishRound(humanWon ? RoundOutcome.HUMAN_WIN : RoundOutcome.BOT_WIN);
    }

    private boolean finishRound(RoundOutcome outcome) {
        BotIdentity.requireMainThread();
        if (state != State.LIVE || !isOwned()) return false;
        state = State.ROUND_END;
        clearPendingDeaths();
        currentRound.setRoundStatus(RoundStatus.END);
        currentRound.closeStatistics(outcome != RoundOutcome.HUMAN_WIN, outcome != RoundOutcome.BOT_WIN);
        switch (outcome) {
            case HUMAN_WIN -> humanWins++;
            case BOT_WIN -> botWins++;
            case DRAW -> drawRounds++;
        }
        status = MatchStatus.END;
        initMatchStatsGuis();
        MatchStatsGui humanGui =
                matchStatsGuis.get(ProfileManager.getInstance().getUuids().get(human));
        MatchStatsGui botGui = matchStatsGuis.get(sessionId);
        if (actor != null) actor.pause();
        sendLanguage(outcome == RoundOutcome.DRAW ? "ROUND-DRAW" : "ROUND-END", scoreTokens());
        if (humanGui != null
                && botGui != null
                && humanGui.getGui().containsKey(currentRound.getRoundNumber())
                && botGui.getGui().containsKey(currentRound.getRoundNumber())) {
            sendLanguage(
                    "ROUND-INVENTORIES",
                    Map.of(
                            "%matchId%", id.toString(),
                            "%human_uuid%",
                                    ProfileManager.getInstance()
                                            .getUuids()
                                            .get(human)
                                            .toString(),
                            "%bot_uuid%", sessionId.toString(),
                            "%round%", String.valueOf(currentRound.getRoundNumber()),
                            "%human%", human.getName(),
                            "%bot%", getOpponentName()));
        }
        roundEndTicks = Math.clamp(ladder.getRoundEndDelay(), 0, 30) * 20;
        return true;
    }

    private void clearPendingDeaths() {
        pendingHumanDeath = false;
        pendingBotDeath = false;
        pendingDeathGeneration = -1L;
    }

    @Override
    public void initMatchStatsGuis() {
        if (!ZonePractice.getInstance().isEnabled()
                || currentRound == null
                || currentRound.getRoundStatus() != RoundStatus.END) return;
        UUID humanUuid = ProfileManager.getInstance().getUuids().get(human);
        Statistic humanStatistic = currentRound.getStatistics().get(humanUuid);
        Statistic botStatistic = currentRound.getStatistics().get(sessionId);
        if (humanUuid == null
                || humanStatistic == null
                || !humanStatistic.isSet()
                || humanStatistic.getEndInventory() == null
                || botStatistic == null
                || !botStatistic.isSet()
                || botStatistic.getEndInventory() == null) return;
        matchStatsGuis.computeIfAbsent(humanUuid, uuid -> new MatchStatsGui(this, uuid, human.getName()));
        matchStatsGuis.computeIfAbsent(sessionId, uuid -> new MatchStatsGui(this, uuid, getOpponentName()));
        matchStatsGuis.get(humanUuid).update();
        matchStatsGuis.get(sessionId).update();
    }

    public void recordAcceptedDamage(UUID attackerId, double amount) {
        BotIdentity.requireMainThread();
        if (state != State.LIVE || !isOwned() || attackerId == null || !Double.isFinite(amount) || amount <= 0.0)
            return;
        if (humanId.equals(attackerId)) {
            humanHits++;
            humanDamage += Math.min(Double.MAX_VALUE - humanDamage, amount);
        } else if (actorToken != null && actorToken.playerId().equals(attackerId) && BotIdentity.owns(actorToken)) {
            botHits++;
            botDamage += Math.min(Double.MAX_VALUE - botDamage, amount);
        }
    }

    public void trackProjectile(Projectile projectile) {
        BotIdentity.requireMainThread();
        if (projectile instanceof AbstractArrow && !BlockUtil.hasMetadata(projectile, FIGHT_ENTITY))
            BlockUtil.setMetadata(projectile, FIGHT_ENTITY, this);
        if (!getFightChange().containsEntity(projectile)) addEntityChange(projectile);
    }

    public boolean markRoundDeath(UUID participantId) {
        BotIdentity.requireMainThread();
        if (state != State.LIVE || !isOwned() || participantId == null) return false;
        boolean humanDeath = humanId.equals(participantId);
        boolean botDeath =
                actorToken != null && actorToken.playerId().equals(participantId) && BotIdentity.owns(actorToken);
        if (!humanDeath && !botDeath) return false;
        if (pendingDeathGeneration != generation) {
            pendingHumanDeath = false;
            pendingBotDeath = false;
            pendingDeathGeneration = generation;
        }
        if (humanDeath) pendingHumanDeath = true;
        if (botDeath) pendingBotDeath = true;
        return true;
    }

    public void resolveRoundDeaths() {
        BotIdentity.requireMainThread();
        if (state != State.LIVE || !isOwned()) return;
        if (actor == null
                || actorToken == null
                || !BotIdentity.owns(actorToken)
                || !actorToken.playerId().equals(actor.getPlayer().getUniqueId())
                || !actor.getPlayer().isValid()
                || Bukkit.getEntity(actorToken.playerId()) != actor.getPlayer()) {
            close(false, BotPracticeResult.Reason.PROVIDER_LOSS);
            return;
        }

        var cuboid = arena.getCuboid();
        int deadZone = (arena.isDeadZone() ? arena.getDeadZoneValue() : cuboid.getLowerY());
        if (!markBoundaryDeath(human, humanId, cuboid, deadZone)
                || !markBoundaryDeath(actor.getPlayer(), actorToken.playerId(), cuboid, deadZone)) {
            close(false, BotPracticeResult.Reason.PROVIDER_LOSS);
            return;
        }
        if (pendingDeathGeneration != generation) return;
        if (pendingHumanDeath && pendingBotDeath) finishRound(RoundOutcome.DRAW);
        else if (pendingHumanDeath) finishRound(RoundOutcome.BOT_WIN);
        else if (pendingBotDeath) finishRound(RoundOutcome.HUMAN_WIN);
    }

    private boolean markBoundaryDeath(
            Player participant, UUID participantId, dev.nandi0813.practice.util.Cuboid cuboid, int deadZone) {
        Location location = participant.getLocation();
        if (location == null || location.getWorld() == null) return false;
        try {
            location.checkFinite();
        } catch (IllegalArgumentException invalidLocation) {
            return false;
        }
        if (location.getWorld() != cuboid.getWorld() || !cuboid.contains(location) || location.getBlockY() <= deadZone)
            markRoundDeath(participantId);
        return true;
    }

    private Map<String, String> scoreTokens() {
        return Map.of("%humanWins%", String.valueOf(humanWins), "%botWins%", String.valueOf(botWins));
    }

    private void setupFailed(String message) {
        setupFailed(message, null);
    }

    private void setupFailed(String message, Throwable failure) {
        if (failure == null) ZonePractice.getInstance().getLogger().warning(message);
        else ZonePractice.getInstance().getLogger().log(Level.SEVERE, message, failure);
        try {
            if (human.isOnline() && isOwned()) sendLanguage("FAILED", Map.of());
        } finally {
            close(false, BotPracticeResult.Reason.SETUP_FAILED);
        }
    }

    private void sendLanguage(String path, Map<String, String> replacements) {
        String message = LanguageManager.getString("BOT-PRACTICE." + path);
        for (var entry : replacements.entrySet()) message = message.replace(entry.getKey(), entry.getValue());
        Common.sendMMMessage(human, message);
    }

    private void sendResult(BotPracticeResult result) {
        if (quit || !human.isOnline()) return;
        String outcome = switch (result.reason()) {
            case HUMAN_WIN -> "WIN";
            case BOT_WIN -> "LOSS";
            default -> "ENDED";
        };
        int seconds = result.liveTicks() / 20;
        Map<String, String> tokens = Map.of(
                "%humanWins%", String.valueOf(result.humanWins()),
                "%botWins%", String.valueOf(result.botWins()),
                "%difficulty%", options.label(),
                "%ladder%", ladder.getDisplayName(),
                "%duration%", String.format(Locale.ROOT, "%d:%02d", seconds / 60, seconds % 60),
                "%humanHits%", String.valueOf(result.humanHits()),
                "%botHits%", String.valueOf(result.botHits()),
                "%humanDamage%", String.format(Locale.ROOT, "%.1f", result.humanDamage()),
                "%botDamage%", String.format(Locale.ROOT, "%.1f", result.botDamage()));
        sendLanguage("RESULT." + outcome, tokens);
        for (String line : LanguageManager.getList("BOT-PRACTICE.RESULT.LINES")) {
            for (var entry : tokens.entrySet()) line = line.replace(entry.getKey(), entry.getValue());
            Common.sendMMMessage(human, line);
        }
        String command = setupCommand();
        if (command != null) sendLanguage("RESULT.ACTIONS", Map.of("%setupCommand%", command));
    }

    private String setupCommand() {
        try {
            String command = provider.getSetupCommand();
            return command != null && command.matches("[a-z0-9_-]{1,32}") ? command : null;
        } catch (RuntimeException failure) {
            ZonePractice.getInstance().getLogger().log(Level.WARNING, "Could not read the bot setup command.", failure);
            return null;
        }
    }

    public String getOpponentName() {
        return LanguageManager.getString("BOT-PRACTICE.BOT-NAME");
    }

    @Override
    protected void killPlayer(Player player, String deathMessage) {
        if (player != null && humanId.equals(player.getUniqueId())) markRoundDeath(humanId);
    }

    @Override
    public void killPlayer(Player player, Player killer, String deathMessage) {
        if (player != null && humanId.equals(player.getUniqueId())) markRoundDeath(humanId);
    }

    @Override
    public void removePlayer(Player player, boolean ignoredQuit) {
        if (player != null && humanId.equals(player.getUniqueId())) close(false);
    }

    public void close(boolean isQuit) {
        close(isQuit, isQuit ? BotPracticeResult.Reason.FORFEIT : BotPracticeResult.Reason.ADMIN_ABORT);
    }

    public void close(boolean isQuit, BotPracticeResult.Reason reason) {
        BotIdentity.requireMainThread();
        quit |= isQuit;
        if (state == State.CLOSED) return;
        if (state != State.FINISHING) {
            state = State.FINISHING;
            status = MatchStatus.OVER;
            terminalReason = terminalReason == null ? reason : terminalReason;
            generation++;
            getGateController().stop();
            clearPendingDeaths();
            if (startedLive) {
                Arena main = mainArena();
                String arenaName = main != null && main.getName() != null ? main.getName() : arena.getName();
                BotPracticeResult result = new BotPracticeResult(
                        UUID.randomUUID(),
                        humanId,
                        sessionId,
                        ladder.getName(),
                        arenaName,
                        terminalReason,
                        winsNeeded,
                        humanWins,
                        botWins,
                        drawRounds,
                        totalLiveTicks,
                        humanHits,
                        botHits,
                        humanDamage,
                        botDamage);
                manager.storeResult(
                        result,
                        new BotSetup(
                                ladder.getName(), isPlayerSelectedArena() ? arenaName : null, winsNeeded, options));
                sendResult(result);
            }
        }
        if (ticker != null) {
            ticker.cancel();
            ticker = null;
        }
        if (actor != null) {
            try {
                actor.pause();
            } catch (RuntimeException | Error failure) {
                ZonePractice.getInstance().getLogger().log(Level.WARNING, "Could not pause bot during close.", failure);
            }
        }
        if (spawnInProgress) return;
        retryClose();
    }

    @Override
    public void endMatch() {
        close(false);
    }

    private void retryClose() {
        if (state != State.FINISHING || spawnInProgress || cleanupInProgress) return;
        cleanupInProgress = true;
        try {
            for (Player spectator : new ArrayList<>(spectators)) removeSpectator(spectator);
            if (actor != null) {
                BotOpponent disposing = actor;
                UUID disposingId = actorToken != null
                        ? actorToken.playerId()
                        : disposing.getPlayer().getUniqueId();
                disposing.remove();
                if (disposing.getPlayer().isValid() || Bukkit.getEntity(disposingId) != null)
                    throw new IllegalStateException("Bot body remains after native removal");
                manager.bodyRemoved(disposingId, this);
                releaseToken();
                actor = null;
            } else if (actorToken != null) {
                if (Bukkit.getEntity(actorToken.playerId()) != null)
                    throw new IllegalStateException("Reserved bot identity still has a Bukkit entity");
                releaseToken();
            }
            getFightChange().rollbackOwnedChangesNow();
            MatchManager matches = MatchManager.getInstance();
            boolean ownsEntry = matches.getPlayerMatches().get(human) == this;
            if (profileChangedToMatch && ownsEntry) {
                Profile profile = ProfileManager.getInstance().getProfiles().get(humanId);
                if (profile != null && profile.getStatus() == ProfileStatus.MATCH) {
                    if (quit || !human.isOnline()) profile.setStatus(ProfileStatus.OFFLINE);
                    else profile.setStatus(ProfileStatus.LOBBY);
                }
            }
            ownsEntry = matches.getPlayerMatches().get(human) == this;
            if (belowNameInitialized && ownsEntry) {
                removePlayerFromBelowName(human);
                belowNameInitialized = false;
            }
            ownsEntry = matches.getPlayerMatches().get(human) == this;
            if (ownsEntry && currentRound != null) currentRound.closeAllStatistics();
            if (ownsEntry && matches.getPlayerMatches().get(human) == this) clearStatistics();
            ownsEntry = matches.getPlayerMatches().get(human) == this;
            if (ownsEntry
                    && !quit
                    && human.isOnline()
                    && ZonePractice.getInstance().isEnabled()) {
                InventoryManager.getInstance().setLobbyInventory(human, true, this);
            } else if (ownsEntry && !quit && human.isOnline()) {
                Profile profile = ProfileManager.getInstance().getProfiles().get(humanId);
                if (profile != null) profile.setStatus(ProfileStatus.LOBBY);
                if (matches.getPlayerMatches().get(human) == this) PlayerUtil.clearPlayer(human, true, false, true);
            }
            if (matches.getPlayerMatches().get(human) == this) {
                StatisticListener.getCURRENT_CPS().remove(human);
                StatisticListener.getCPS().remove(human);
                StatisticListener.getCURRENT_COMBO().remove(human);
            }
            if (matches.getPlayerMatches().get(human) == this)
                matches.getPlayerMatches().remove(human, this);
            boolean retainStatistics = ZonePractice.getInstance().isEnabled() && !matchStatsGuis.isEmpty();
            if (retainStatistics) {
                rounds.entrySet().removeIf(entry -> entry.getValue().getRoundStatus() != RoundStatus.END);
                if (!statisticsExpiryScheduled) {
                    statisticsExpiryScheduled = true;
                    DeleteRunnable.start(this);
                }
            } else {
                matches.getMatches().remove(id, this);
                matchStatsGuis.clear();
                rounds.clear();
            }
            matches.getLiveMatches().remove(this);
            players.clear();
            matchPlayers.clear();
            ArenaManager.getInstance().releaseBotArena(arena, sessionId);
            manager.closed(this);
            state = State.CLOSED;
        } catch (RuntimeException | Error failure) {
            ZonePractice.getInstance()
                    .getLogger()
                    .log(Level.SEVERE, "Bot match cleanup failed; retaining ownership for retry.", failure);
            scheduleCloseRetry();
        } finally {
            cleanupInProgress = false;
        }
    }

    private void scheduleCloseRetry() {
        if (ticker != null) ticker.cancel();
        ZonePractice plugin = ZonePractice.getInstance();
        if (plugin != null && plugin.isEnabled() && !manager.isClosing())
            ticker = Bukkit.getScheduler().runTaskLater(plugin, this::retryClose, 20L);
    }

    private void clearStatistics() {
        for (Statistic statistic : new ArrayList<>(
                currentRound == null ? List.of() : currentRound.getStatistics().values())) {
            Player player = Bukkit.getPlayer(statistic.getUuid());
            if (player != null) {
                StatisticListener.getCURRENT_CPS().remove(player);
                StatisticListener.getCPS().remove(player);
                StatisticListener.getCURRENT_COMBO().remove(player);
            }
        }
        clearRoundDeathCauses();
    }

    private void removeActorAndToken() {
        if (actor != null) {
            BotOpponent removing = actor;
            UUID removingId = actorToken != null
                    ? actorToken.playerId()
                    : removing.getPlayer().getUniqueId();
            removing.remove();
            if (removing.getPlayer().isValid() || Bukkit.getEntity(removingId) != null)
                throw new IllegalStateException("Bot body remains after native removal");
            manager.bodyRemoved(removingId, this);
            actor = null;
            releaseToken();
        }
    }

    private void releaseToken() {
        if (actorToken != null) {
            BotIdentity.release(actorToken);
            actorToken = null;
        }
    }

    private boolean isOwned() {
        return manager.owns(this)
                && state != State.FINISHING
                && state != State.CLOSED
                && (!profileChangedToMatch
                        || MatchManager.getInstance().getPlayerMatches().get(human) == this);
    }

    private boolean isOwnedOrStarting() {
        return isOwned();
    }

    public boolean ownsBody(UUID uuid) {
        return uuid != null && actorToken != null && uuid.equals(actorToken.playerId());
    }

    @Override
    public BotRound getCurrentRound() {
        return currentRound;
    }

    @Override
    public int getWonRounds(Player player) {
        return player != null && player.getUniqueId().equals(humanId) ? humanWins : 0;
    }

    @Override
    public void teleportPlayer(Player player) {
        if (player == null || !humanId.equals(player.getUniqueId()))
            throw new IllegalArgumentException("Bot matches only teleport the human participant");
        if (!human.teleport(arena.getPosition1())) throw new IllegalStateException("Human teleport was cancelled");
    }

    @Override
    public Object getMatchWinner() {
        return humanWins >= winsNeeded ? human : null;
    }

    @Override
    public boolean isEndMatch() {
        return humanWins >= winsNeeded || botWins >= winsNeeded;
    }

    @Override
    public boolean canDisplay() {
        return state == State.LIVE && isOwned();
    }

    @Override
    public void addSpectator(Player player, Player target, boolean teleport, boolean message) {
        BotIdentity.requireMainThread();
        if (player == null) return;
        if (spectators.contains(player)) {
            Common.sendMMMessage(player, LanguageManager.getString("SPECTATE.MATCH.ALREADY-SPECTATING"));
            return;
        }
        if (!canJoinSpectator(player) || (target != null && target != human)) return;
        MatchSpectateStartEvent event = new MatchSpectateStartEvent(player, this);
        Bukkit.getPluginManager().callEvent(event);
        if (event.isCancelled() || !canJoinSpectator(player) || (target != null && target != human)) return;

        SpectatorManager spectatorManager = SpectatorManager.getInstance();
        Spectatable previous = spectatorManager.getSpectators().get(player);
        if (previous != null) previous.removeSpectator(player);
        if (!canJoinSpectator(player) || (target != null && target != human)) return;

        spectators.add(player);
        spectatorManager.getSpectators().put(player, this);
        try {
            if (!spectatorRegistrationOwned(player)) return;
            addPlayerToBelowName(player);
            if (!spectatorRegistrationOwned(player)) return;
            Profile profile = ProfileManager.getInstance().getProfile(player);
            if (profile == null) {
                removeSpectator(player);
                return;
            }
            profile.setStatus(ProfileStatus.SPECTATE);
            if (!spectatorRegistrationOwned(player)) return;
            if (teleport) {
                Player destination = target == null ? human : target;
                if (!player.teleport(destination, PlayerTeleportEvent.TeleportCause.PLUGIN)) {
                    removeSpectator(player);
                    return;
                }
                if (!spectatorRegistrationOwned(player)) return;
            }
            if (profile.isStaffMode()) {
                InventoryManager.getInstance().setStaffModeInventory(player);
                if (!spectatorRegistrationOwned(player)) return;
                player.setFlySpeed((float) InventoryManager.STAFF_SPECTATOR_SPEED / 10);
            } else {
                InventoryManager.getInstance().setInventory(player, Inventory.InventoryType.SPECTATE_MATCH);
            }
            if (!spectatorRegistrationOwned(player)) return;
            profile.setStatus(ProfileStatus.SPECTATE);
            if (!spectatorRegistrationOwned(player)) return;
            PlayerHider.getInstance().showSpectatingMatch(player, this);
            if (!spectatorRegistrationOwned(player)) return;
            entityVanish(player);
            if (!spectatorRegistrationOwned(player)) return;
            BotOpponent visibleActor = actor;
            if (visibleActor == null
                    || actorToken == null
                    || !isOwned()
                    || !actorToken.playerId().equals(visibleActor.getPlayer().getUniqueId())
                    || !BotIdentity.owns(actorToken)) {
                if (isOwned() && spectatorManager.getSpectators().get(player) == this) removeSpectator(player);
                return;
            }
            visibleActor.show(player);
            if (!spectatorRegistrationOwned(player) || actor != visibleActor || !isOwned()) return;
            if (message)
                sendMessage(
                        LanguageManager.getString("SPECTATE.MATCH.SPECTATE-START")
                                .replace("%player%", player.getName()),
                        true);
            if (spectatorRegistrationOwned(player))
                spectatorManager.getSpectatorMenuGui().update();
        } catch (RuntimeException | LinkageError failure) {
            ZonePractice.getInstance()
                    .getLogger()
                    .log(Level.WARNING, "Could not register bot-match spectator.", failure);
            if (isOwned() && spectatorManager.getSpectators().get(player) == this) removeSpectator(player);
        }
    }

    private boolean canJoinSpectator(Player player) {
        if (!isOwned()
                || player == null
                || !player.isOnline()
                || !(state == State.LIVE || state == State.COUNTDOWN || state == State.ROUND_END)
                || player == human
                || (actor != null && player == actor.getPlayer())
                || BotIdentity.isManaged(player.getUniqueId())) return false;
        Profile profile = ProfileManager.getInstance().getProfile(player);
        if (profile == null
                || !(profile.getStatus() == ProfileStatus.LOBBY
                        || profile.getStatus() == ProfileStatus.SPECTATE
                        || profile.getStatus() == ProfileStatus.STAFF_MODE)
                || profile.getFollowTarget() != null
                || PartyManager.getInstance().getParty(player) != null
                || MatchManager.getInstance().getPlayerMatches().containsKey(player)) return false;
        return isAllowSpectators() || player.hasPermission("zpp.bypass.spectate");
    }

    private boolean spectatorRegistrationOwned(Player player) {
        return isOwned()
                && spectators.contains(player)
                && SpectatorManager.getInstance().getSpectators().get(player) == this;
    }

    @Override
    public void removeSpectator(Player player) {
        BotIdentity.requireMainThread();
        if (!spectators.contains(player)) return;
        SpectatorManager spectatorManager = SpectatorManager.getInstance();
        boolean ownedRegistration = spectatorManager.getSpectators().get(player) == this;
        BotOpponent currentActor = actor;
        if (currentActor != null && actorToken != null && BotIdentity.owns(actorToken)) currentActor.hide(player);
        removePlayerFromBelowName(player);
        spectators.remove(player);
        spectatorManager.getSpectators().remove(player, this);
        if (ownedRegistration) {
            try {
                Bukkit.getPluginManager().callEvent(new MatchSpectateEndEvent(player, this));
            } catch (RuntimeException | LinkageError failure) {
                ZonePractice.getInstance()
                        .getLogger()
                        .log(Level.WARNING, "Could not complete bot spectator end event.", failure);
            }
        }
        Profile profile = ProfileManager.getInstance().getProfile(player);
        boolean restore = profile != null
                && profile.getStatus() == ProfileStatus.SPECTATE
                && !spectatorManager.getSpectators().containsKey(player)
                && !MatchManager.getInstance().getPlayerMatches().containsKey(player);
        ZonePractice plugin = ZonePractice.getInstance();
        if (restore && player.isOnline() && plugin != null && plugin.isEnabled()) {
            try {
                InventoryManager.getInstance().setLobbyInventory(player, true);
            } catch (RuntimeException | LinkageError failure) {
                if (profile.getStatus() == ProfileStatus.SPECTATE
                        && !spectatorManager.getSpectators().containsKey(player)
                        && !MatchManager.getInstance().getPlayerMatches().containsKey(player))
                    profile.setStatus(ProfileStatus.LOBBY);
                ZonePractice.getInstance()
                        .getLogger()
                        .log(Level.WARNING, "Could not restore bot-match spectator.", failure);
            }
        } else if (restore) {
            profile.setStatus(player.isOnline() ? ProfileStatus.LOBBY : ProfileStatus.OFFLINE);
            if (player.isOnline() && (plugin == null || !plugin.isEnabled()))
                PlayerUtil.clearPlayer(player, true, false, true);
        }
        if (plugin != null && plugin.isEnabled())
            spectatorManager.getSpectatorMenuGui().update();
    }

    @Override
    public java.util.List<Player> getActivePlayerList() {
        return players;
    }

    @Override
    public dev.nandi0813.practice.util.Cuboid getCuboid() {
        return arena.getCuboid();
    }

    @Override
    public boolean isBuild() {
        return false;
    }

    @Override
    public dev.nandi0813.practice.manager.gui.GUIItem getSpectatorMenuItem() {
        return super.getSpectatorMenuItem();
    }

    private final class FightView implements BotFightView {
        @Override
        public int getTeam() {
            return 1;
        }

        @Override
        public List<Player> getEnemies() {
            return human.isOnline() ? List.of(human) : List.of();
        }

        @Override
        public List<Player> getAllies() {
            return List.of();
        }

        @Override
        public String getMatchId() {
            return BotMatch.this.getMatchId();
        }

        @Override
        public int getRoundNumber() {
            return currentRound == null ? 0 : currentRound.getRoundNumber();
        }

        @Override
        public int getRoundTicks() {
            return state == State.LIVE ? roundLiveTicks : 0;
        }

        @Override
        public boolean isLive() {
            return state == State.LIVE;
        }

        @Override
        public BoundingBox getArenaBounds() {
            Cuboid cuboid = arena.getCuboid();
            return new BoundingBox(
                    cuboid.getLowerX(),
                    cuboid.getLowerY(),
                    cuboid.getLowerZ(),
                    cuboid.getUpperX() + 1,
                    cuboid.getUpperY() + 1,
                    cuboid.getUpperZ() + 1);
        }

        @Override
        public int getDeadZoneY() {
            return arena.isDeadZone()
                    ? arena.getDeadZoneValue()
                    : arena.getCuboid().getLowerY();
        }

        @Override
        public String getLadderName() {
            return ladder.getName();
        }
    }
}
