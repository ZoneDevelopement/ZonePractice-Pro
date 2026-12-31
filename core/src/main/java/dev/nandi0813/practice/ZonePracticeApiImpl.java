package dev.nandi0813.practice;

import dev.nandi0813.api.Enum.DivisionName;
import dev.nandi0813.api.Enum.LeaderboardType;
import dev.nandi0813.api.Enum.PlayerState;
import dev.nandi0813.api.Enum.WeightClass;
import dev.nandi0813.api.Interface.ArenaLease;
import dev.nandi0813.api.Interface.BotRegistry;
import dev.nandi0813.api.Interface.CosmeticsRegistry;
import dev.nandi0813.api.Interface.FFA;
import dev.nandi0813.api.Interface.HotbarItemRegistry;
import dev.nandi0813.api.Interface.LeaderboardEntry;
import dev.nandi0813.api.Interface.NameDecorationRegistry;
import dev.nandi0813.api.Interface.Party;
import dev.nandi0813.api.Interface.Queue;
import dev.nandi0813.api.Interface.QueueMenuRegistry;
import dev.nandi0813.api.Utilities.PlayerNametag;
import dev.nandi0813.api.ZonePracticeApi;
import dev.nandi0813.practice.manager.api.ApiEventUtil;
import dev.nandi0813.practice.manager.api.ArenaLeaseRegistry;
import dev.nandi0813.practice.manager.api.BotRegistryImpl;
import dev.nandi0813.practice.manager.api.CosmeticsRegistryImpl;
import dev.nandi0813.practice.manager.api.HotbarItemRegistryImpl;
import dev.nandi0813.practice.manager.api.NameDecorationRegistryImpl;
import dev.nandi0813.practice.manager.api.QueueMenuRegistryImpl;
import dev.nandi0813.practice.manager.arena.arenas.Arena;
import dev.nandi0813.practice.manager.division.Division;
import dev.nandi0813.practice.manager.division.DivisionManager;
import dev.nandi0813.practice.manager.division.DivisionUtil;
import dev.nandi0813.practice.manager.fight.event.EventManager;
import dev.nandi0813.practice.manager.fight.ffa.FFAManager;
import dev.nandi0813.practice.manager.fight.match.Match;
import dev.nandi0813.practice.manager.fight.match.MatchManager;
import dev.nandi0813.practice.manager.fight.match.type.duel.Duel;
import dev.nandi0813.practice.manager.gui.guis.cosmetics.CosmeticsHubGui;
import dev.nandi0813.practice.manager.inventory.InventoryUtil;
import dev.nandi0813.practice.manager.ladder.LadderManager;
import dev.nandi0813.practice.manager.ladder.abstraction.Ladder;
import dev.nandi0813.practice.manager.ladder.abstraction.normal.NormalLadder;
import dev.nandi0813.practice.manager.ladder.util.LadderUtil;
import dev.nandi0813.practice.manager.leaderboard.Leaderboard;
import dev.nandi0813.practice.manager.leaderboard.LeaderboardManager;
import dev.nandi0813.practice.manager.leaderboard.types.LbMainType;
import dev.nandi0813.practice.manager.leaderboard.types.LbSecondaryType;
import dev.nandi0813.practice.manager.party.PartyManager;
import dev.nandi0813.practice.manager.profile.Profile;
import dev.nandi0813.practice.manager.profile.ProfileManager;
import dev.nandi0813.practice.manager.profile.enums.ProfileStatus;
import dev.nandi0813.practice.manager.profile.group.Group;
import dev.nandi0813.practice.manager.profile.statistics.LadderStats;
import dev.nandi0813.practice.manager.queue.QueueManager;
import dev.nandi0813.practice.manager.queue.QueueModes;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.ServicePriority;

public class ZonePracticeApiImpl extends ZonePracticeApi {

    @SuppressWarnings("deprecation")
    public static void setup() {
        ZonePracticeApiImpl api = new ZonePracticeApiImpl();
        ZonePracticeApi.instance = api;
        Bukkit.getServicesManager()
                .register(ZonePracticeApi.class, api, ZonePractice.getInstance(), ServicePriority.Normal);
    }

    @Override
    public String getPlayerDivision(Player player, DivisionName divisionName) {
        Profile profile = ProfileManager.getInstance().getProfile(player);
        if (profile == null) return null;
        if (profile.getStats().getDivision() == null) return null;

        return switch (divisionName) {
            case FULL -> profile.getStats().getDivision().getFullName();
            case SHORT -> profile.getStats().getDivision().getShortName();
        };
    }

    @Override
    public int getPlayerUnRankedLeft(Player player) {
        Profile profile = ProfileManager.getInstance().getProfile(player);
        if (profile == null) return -1;

        return profile.getUnrankedLeft();
    }

    @Override
    public int getPlayerRankedLeft(Player player) {
        Profile profile = ProfileManager.getInstance().getProfile(player);
        if (profile == null) return -1;

        return profile.getRankedLeft();
    }

    @Override
    public void resetPlayerUnRanked(Player player) {
        Profile profile = ProfileManager.getInstance().getProfile(player);
        if (profile == null) return;

        Group group = profile.getGroup();
        if (group == null) return;

        profile.setUnrankedLeft(group.getUnrankedLimit());
    }

    @Override
    public void resetPlayerRanked(Player player) {
        Profile profile = ProfileManager.getInstance().getProfile(player);
        if (profile == null) return;

        Group group = profile.getGroup();
        if (group == null) return;

        profile.setRankedLeft(group.getRankedLimit());
    }

    @Override
    public void addPlayerUnRanked(Player player, int i) {
        Profile profile = ProfileManager.getInstance().getProfile(player);
        if (profile == null) return;

        profile.setUnrankedLeft(Group.add(profile.getUnrankedLeft(), i));
    }

    @Override
    public void addPlayerRanked(Player player, int i) {
        Profile profile = ProfileManager.getInstance().getProfile(player);
        if (profile == null) return;

        profile.setRankedLeft(Group.add(profile.getRankedLeft(), i));
    }

    @Override
    public void endMatch(Player player, String s) {
        Match match = MatchManager.getInstance().getLiveMatchByPlayer(player);
        if (match == null) return;

        if (s != null) match.sendMessage(s, true);

        match.endMatch();
    }

    @Override
    public int getElo(Player player, String ladderName) {
        Profile profile = ProfileManager.getInstance().getProfile(player);
        if (profile == null) return -1;

        NormalLadder ladder = LadderManager.getInstance().getLadder(ladderName);
        if (ladder == null) return -1;
        if (!ladder.isRanked() || !QueueModes.rankedEnabled()) return -1;

        return profile.getStats().getLadderStat(ladder).getElo();
    }

    @Override
    public int getExperience(Player player) {
        Profile profile = ProfileManager.getInstance().getProfile(player);
        if (profile == null) return -1;

        return profile.getStats().getExperience();
    }

    @Override
    public void addExperience(Player player, int amount) {
        if (amount <= 0 || ProfileManager.getInstance().getProfile(player) == null) return;

        DivisionManager.getInstance().addExperience(player, amount);
    }

    @Override
    public int getLadderWins(Player player, String ladderName, WeightClass weightClass) {
        Profile profile = ProfileManager.getInstance().getProfile(player);
        if (profile == null) return -1;

        NormalLadder ladder = LadderManager.getInstance().getLadder(ladderName);
        if (ladder == null) return -1;

        LadderStats stats = profile.getStats().getLadderStat(ladder);
        return switch (weightClass) {
            case RANKED -> ladder.isRanked() && QueueModes.rankedEnabled() ? stats.getRankedWins() : -1;
            case UNRANKED -> stats.getUnRankedWins();
        };
    }

    @Override
    public int getLadderLosses(Player player, String ladderName, WeightClass weightClass) {
        Profile profile = ProfileManager.getInstance().getProfile(player);
        if (profile == null) return -1;

        NormalLadder ladder = LadderManager.getInstance().getLadder(ladderName);
        if (ladder == null) return -1;

        LadderStats stats = profile.getStats().getLadderStat(ladder);
        return switch (weightClass) {
            case RANKED -> ladder.isRanked() && QueueModes.rankedEnabled() ? stats.getRankedLosses() : -1;
            case UNRANKED -> stats.getUnRankedLosses();
        };
    }

    @Override
    public int getGlobalWins(Player player) {
        Profile profile = ProfileManager.getInstance().getProfile(player);
        if (profile == null) return -1;

        return profile.getStats().getGlobalWins();
    }

    @Override
    public PlayerNametag getPlayerNametag(Player player) {
        Profile profile = ProfileManager.getInstance().getProfile(player);
        if (profile == null) {
            return null;
        }

        return InventoryUtil.getLobbyNametag(profile);
    }

    @Override
    public PlayerState getPlayerState(Player player) {
        Profile profile = ProfileManager.getInstance().getProfile(player);
        if (profile == null) return PlayerState.UNKNOWN;

        return ApiEventUtil.toPlayerState(profile.getStatus());
    }

    @Override
    public Match getMatch(Player player) {
        return MatchManager.getInstance().getLiveMatchByPlayer(player);
    }

    @Override
    public Match getSpectatingMatch(Player player) {
        return MatchManager.getInstance().getLiveMatchBySpectator(player);
    }

    @Override
    public Match getMatchById(String matchId) {
        if (matchId == null) return null;
        return MatchManager.getInstance().getMatches().get(matchId);
    }

    @Override
    public FFA getFfa(Player player) {
        return FFAManager.getInstance().getFFAByPlayer(player);
    }

    @Override
    public dev.nandi0813.api.Interface.Event getEvent(Player player) {
        return EventManager.getInstance().getEventByPlayer(player);
    }

    @Override
    public Party getParty(Player player) {
        return PartyManager.getInstance().getParty(player);
    }

    @Override
    public Queue getQueue(Player player) {
        return QueueManager.getInstance().getQueue(player);
    }

    @Override
    public List<String> getLadderNames() {
        return LadderManager.getInstance().getEnabledLadders().stream()
                .map(Ladder::getName)
                .toList();
    }

    @Override
    public int getLadderKills(Player player, String ladderName) {
        LadderStats stats = getLadderStats(player, ladderName);
        return stats != null ? stats.getKills() : -1;
    }

    @Override
    public int getLadderDeaths(Player player, String ladderName) {
        LadderStats stats = getLadderStats(player, ladderName);
        return stats != null ? stats.getDeaths() : -1;
    }

    @Override
    public CosmeticsRegistry getCosmeticsRegistry() {
        return CosmeticsRegistryImpl.getInstance();
    }

    @Override
    public HotbarItemRegistry getHotbarItemRegistry() {
        return HotbarItemRegistryImpl.getInstance();
    }

    @Override
    public QueueMenuRegistry getQueueMenuRegistry() {
        return QueueMenuRegistryImpl.getInstance();
    }

    @Override
    public void openCosmeticsMenu(Player player) {
        Profile profile = ProfileManager.getInstance().getProfile(player);
        if (profile == null) return;
        if (profile.getStatus() != ProfileStatus.LOBBY && profile.getStatus() != ProfileStatus.STAFF_MODE) return;

        new CosmeticsHubGui(profile).open(player);
    }

    @Override
    public NameDecorationRegistry getNameDecorationRegistry() {
        return NameDecorationRegistryImpl.getInstance();
    }

    @Override
    public BotRegistry getBotRegistry() {
        return BotRegistryImpl.getInstance();
    }

    @Override
    public ArenaLease leaseArena(Plugin owner, String arenaName) {
        return ArenaLeaseRegistry.getInstance().lease(owner, arenaName);
    }

    @Override
    public int getWinStreak(Player player) {
        Profile profile = ProfileManager.getInstance().getProfile(player);
        if (profile == null) return -1;

        return profile.getStats().getWinStreak();
    }

    @Override
    public int getBestWinStreak(Player player) {
        Profile profile = ProfileManager.getInstance().getProfile(player);
        if (profile == null) return -1;

        return profile.getStats().getBestWinStreak();
    }

    @Override
    public int getLadderBestWinStreak(Player player, String ladderName, WeightClass weightClass) {
        Profile profile = ProfileManager.getInstance().getProfile(player);
        if (profile == null) return -1;

        NormalLadder ladder = LadderManager.getInstance().getLadder(ladderName);
        if (ladder == null) return -1;

        LadderStats stats = profile.getStats().getLadderStat(ladder);
        return switch (weightClass) {
            case RANKED -> ladder.isRanked() && QueueModes.rankedEnabled() ? stats.getRankedBestWinStreak() : -1;
            case UNRANKED -> stats.getUnRankedBestWinStreak();
        };
    }

    @Override
    public int getKillStreak(Player player) {
        Profile profile = ProfileManager.getInstance().getProfile(player);
        if (profile == null) return -1;

        return profile.getStats().getKillStreak();
    }

    @Override
    public int getBestKillStreak(Player player) {
        Profile profile = ProfileManager.getInstance().getProfile(player);
        if (profile == null) return -1;

        return profile.getStats().getBestKillStreak();
    }

    @Override
    public int getLadderBestKillStreak(Player player, String ladderName) {
        LadderStats stats = getLadderStats(player, ladderName);
        return stats != null ? stats.getBestKillStreak() : -1;
    }

    @Override
    public int getGlobalKills(Player player) {
        Profile profile = ProfileManager.getInstance().getProfile(player);
        if (profile == null) return -1;

        return profile.getStats().getKills();
    }

    @Override
    public int getMatchesPlayed(Player player) {
        Profile profile = ProfileManager.getInstance().getProfile(player);
        if (profile == null) return -1;

        return profile.getStats().getGlobalWins() + profile.getStats().getGlobalLosses();
    }

    @Override
    public long getFirstJoin(Player player) {
        Profile profile = ProfileManager.getInstance().getProfile(player);
        if (profile == null) return -1L;

        return profile.getFirstJoin();
    }

    @Override
    public List<String> getDivisionNames(DivisionName divisionName) {
        return DivisionManager.getInstance().getDivisions().stream()
                .map(division -> divisionName == DivisionName.SHORT ? division.getShortName() : division.getFullName())
                .toList();
    }

    @Override
    public int getLeaderboardPosition(Player player, LeaderboardType type, String ladderName) {
        LeaderboardEntry entry = getLeaderboardEntry(player, type, ladderName);
        return entry != null ? entry.rank() : -1;
    }

    @Override
    public List<LeaderboardEntry> getLeaderboardEntries(LeaderboardType type, String ladder, int limit) {
        Leaderboard leaderboard = board(type, ladder);
        if (leaderboard == null) return List.of();

        int max = Math.clamp(limit, 1, 100);
        List<LeaderboardEntry> entries = new ArrayList<>();
        int rank = 1;
        for (Map.Entry<OfflinePlayer, Integer> entry : leaderboard.getList().entrySet()) {
            if (rank > max) break;

            OfflinePlayer offlinePlayer = entry.getKey();
            String name = offlinePlayer.getName() != null ? offlinePlayer.getName() : "Unknown";
            int score = entry.getValue() != null ? entry.getValue() : 0;
            entries.add(new LeaderboardEntry(offlinePlayer.getUniqueId(), name, rank, score));
            rank++;
        }
        return List.copyOf(entries);
    }

    @Override
    public LeaderboardEntry getLeaderboardEntry(Player player, LeaderboardType type, String ladder) {
        Leaderboard leaderboard = board(type, ladder);
        if (leaderboard == null) return null;

        int rank = 1;
        for (Map.Entry<OfflinePlayer, Integer> entry : leaderboard.getList().entrySet()) {
            if (entry.getKey().getUniqueId().equals(player.getUniqueId())) {
                int score = entry.getValue() != null ? entry.getValue() : 0;
                return new LeaderboardEntry(player.getUniqueId(), player.getName(), rank, score);
            }
            rank++;
        }
        return null;
    }

    private Leaderboard board(LeaderboardType type, String ladderName) {
        if (type == null) return null;

        LbSecondaryType secondaryType =
                type == LeaderboardType.WINS ? LbSecondaryType.WIN : LbSecondaryType.valueOf(type.name());
        NormalLadder ladder = null;
        if (ladderName != null) {
            ladder = LadderManager.getInstance().getLadder(ladderName);
            if (ladder == null) return null;
        }

        Leaderboard leaderboard = LeaderboardManager.getInstance()
                .searchLB(ladder == null ? LbMainType.GLOBAL : LbMainType.LADDER, secondaryType, ladder);
        if (leaderboard == null || leaderboard.getList() == null) return null;
        return leaderboard;
    }

    @Override
    public boolean queuePlayer(Player player, String ladderName, boolean ranked, boolean keepInventoryOpen) {
        if (!QueueModes.isEnabled(ranked)) return false;

        Profile profile = ProfileManager.getInstance().getProfile(player);
        if (profile == null) return false;

        boolean lobbyOrQueue = profile.getStatus() == ProfileStatus.LOBBY || profile.getStatus() == ProfileStatus.QUEUE;
        if (!lobbyOrQueue || profile.isStaffMode() || profile.isParty()) return false;

        NormalLadder ladder = LadderManager.getInstance().getLadder(ladderName);
        if (ladder == null) return false;
        if (ranked && !ladder.isRanked()) return false;

        QueueManager queueManager = QueueManager.getInstance();
        if (isQueuedFor(queueManager.getQueue(player), ladder, ranked)) return true;

        if (ranked) queueManager.createRankedQueue(player, ladder, keepInventoryOpen);
        else queueManager.createUnrankedQueue(player, ladder, keepInventoryOpen);

        return isQueuedFor(queueManager.getQueue(player), ladder, ranked) || profile.getStatus() == ProfileStatus.MATCH;
    }

    @Override
    public Match startMatch(
            Player player1, Player player2, String ladderName, boolean ranked, int rounds, String arenaName) {
        if (ranked && !QueueModes.rankedEnabled()) return null;
        if (player1.equals(player2) || !canStartMatch(player1) || !canStartMatch(player2)) return null;

        NormalLadder ladder = LadderManager.getInstance().getLadder(ladderName);
        if (ladder == null || !ladder.isEnabled() || ladder.isFrozen() || (ranked && !ladder.isRanked())) return null;

        Arena arena = arenaName == null
                ? LadderUtil.getAvailableArena(ladder)
                : ladder.getAvailableArenas().stream()
                        .filter(a -> a.getName().equalsIgnoreCase(arenaName))
                        .findFirst()
                        .orElse(null);
        if (arena == null) return null;

        Duel duel =
                new Duel(ladder, arena, List.of(player1, player2), ranked, rounds > 0 ? rounds : ladder.getRounds());
        duel.setPlayerSelectedArena(arenaName != null);
        duel.startMatch();
        return duel;
    }

    @Override
    public void leaveQueue(Player player, String ladderName) {
        NormalLadder ladder = LadderManager.getInstance().getLadder(ladderName);
        if (ladder == null) return;

        QueueManager.getInstance().leaveQueue(player, ladder);
    }

    @Override
    public void leaveAllQueues(Player player) {
        QueueManager.getInstance().endAllQueuesForPlayer(player, false, null);
    }

    @Override
    public boolean isMultiQueueAllowed(Player player) {
        return QueueManager.getInstance().isMultiQueueAllowed(player);
    }

    @Override
    public List<String> getQueuedLadderNames(Player player) {
        dev.nandi0813.practice.manager.queue.Queue queue =
                QueueManager.getInstance().getQueue(player);
        if (queue == null) return List.of();

        return queue.getQueuedLadders().stream().map(Ladder::getName).toList();
    }

    @Override
    public boolean isQueued(Player player, String ladderName) {
        dev.nandi0813.practice.manager.queue.Queue queue =
                QueueManager.getInstance().getQueue(player);
        if (queue == null) return false;

        NormalLadder ladder = LadderManager.getInstance().getLadder(ladderName);
        return ladder != null && queue.isQueued(ladder);
    }

    @Override
    public int getQueuePlayerCount(String ladderName, boolean ranked) {
        NormalLadder ladder = LadderManager.getInstance().getLadder(ladderName);
        if (ladder == null) return -1;
        if (!QueueModes.isEnabled(ranked)) return 0;

        return QueueManager.getInstance().getQueueSize(ladder, ranked);
    }

    @Override
    public int getQueuePlayerCount(String ladderName) {
        NormalLadder ladder = LadderManager.getInstance().getLadder(ladderName);
        if (ladder == null) return -1;

        return QueueManager.getInstance().getQueueSize(ladder);
    }

    @Override
    public ItemStack getLadderIcon(String ladderName) {
        NormalLadder ladder = LadderManager.getInstance().getLadder(ladderName);
        return ladder != null ? ladder.getIcon() : null;
    }

    @Override
    public String getLadderDisplayName(String ladderName) {
        NormalLadder ladder = LadderManager.getInstance().getLadder(ladderName);
        return ladder != null ? ladder.getDisplayName() : null;
    }

    @Override
    public double getPlayerDivisionProgress(Player player) {
        Profile profile = ProfileManager.getInstance().getProfile(player);
        if (profile == null) return -1;
        if (DivisionManager.getInstance().getDivisions().isEmpty()) return -1;

        Division next = getNextDivision(profile);
        if (next == null) return 100.0;

        return DivisionUtil.getDivisionProgress(profile, next);
    }

    @Override
    public String getPlayerNextDivision(Player player, DivisionName divisionName) {
        Profile profile = ProfileManager.getInstance().getProfile(player);
        if (profile == null) return null;

        Division next = getNextDivision(profile);
        if (next == null) return null;

        return divisionName == DivisionName.SHORT ? next.getShortName() : next.getFullName();
    }

    @Override
    public int getDivisionRequiredElo(String divisionName) {
        Division division = findDivision(divisionName);
        return division != null ? division.getElo() : -1;
    }

    @Override
    public int getDivisionRequiredExperience(String divisionName) {
        Division division = findDivision(divisionName);
        return division != null ? division.getExperience() : -1;
    }

    @Override
    public int getDivisionRequiredWins(String divisionName) {
        Division division = findDivision(divisionName);
        return division != null ? division.getWin() : -1;
    }

    private static boolean isQueuedFor(
            dev.nandi0813.practice.manager.queue.Queue queue, NormalLadder ladder, boolean ranked) {
        return queue != null && queue.isRanked() == ranked && queue.isQueued(ladder);
    }

    private static boolean canStartMatch(Player player) {
        Profile profile = ProfileManager.getInstance().getProfile(player);
        return profile != null
                && profile.getStatus() == ProfileStatus.LOBBY
                && !profile.isStaffMode()
                && !profile.isParty();
    }

    private static Division getNextDivision(Profile profile) {
        List<Division> divisions = DivisionManager.getInstance().getDivisions();
        Division current = profile.getStats().getDivision();
        if (current == null) return divisions.isEmpty() ? null : divisions.getFirst();

        return DivisionManager.getInstance().getNextDivision(current);
    }

    private static Division findDivision(String name) {
        if (name == null) return null;

        for (Division division : DivisionManager.getInstance().getDivisions()) {
            if (division.getConfigName().equalsIgnoreCase(name)
                    || name.equals(division.getFullName())
                    || name.equals(division.getShortName())) return division;
        }
        return null;
    }

    private LadderStats getLadderStats(Player player, String ladderName) {
        Profile profile = ProfileManager.getInstance().getProfile(player);
        if (profile == null) return null;

        NormalLadder ladder = LadderManager.getInstance().getLadder(ladderName);
        if (ladder == null) return null;

        return profile.getStats().getLadderStat(ladder);
    }
}
