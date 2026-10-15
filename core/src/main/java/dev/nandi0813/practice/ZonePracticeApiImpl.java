package dev.nandi0813.practice;

import dev.nandi0813.api.Enum.DivisionName;
import dev.nandi0813.api.Enum.LeaderboardType;
import dev.nandi0813.api.Enum.PlayerState;
import dev.nandi0813.api.Enum.WeightClass;
import dev.nandi0813.api.Interface.CosmeticsRegistry;
import dev.nandi0813.api.Interface.FFA;
import dev.nandi0813.api.Interface.HotbarItemRegistry;
import dev.nandi0813.api.Interface.NameDecorationRegistry;
import dev.nandi0813.api.Interface.Party;
import dev.nandi0813.api.Interface.Queue;
import dev.nandi0813.api.Utilities.PlayerNametag;
import dev.nandi0813.api.ZonePracticeApi;
import dev.nandi0813.practice.manager.api.ApiEventUtil;
import dev.nandi0813.practice.manager.api.CosmeticsRegistryImpl;
import dev.nandi0813.practice.manager.api.HotbarItemRegistryImpl;
import dev.nandi0813.practice.manager.api.NameDecorationRegistryImpl;
import dev.nandi0813.practice.manager.division.DivisionManager;
import dev.nandi0813.practice.manager.fight.event.EventManager;
import dev.nandi0813.practice.manager.fight.ffa.FFAManager;
import dev.nandi0813.practice.manager.fight.match.Match;
import dev.nandi0813.practice.manager.fight.match.MatchManager;
import dev.nandi0813.practice.manager.gui.guis.cosmetics.CosmeticsHubGui;
import dev.nandi0813.practice.manager.inventory.InventoryUtil;
import dev.nandi0813.practice.manager.ladder.LadderManager;
import dev.nandi0813.practice.manager.ladder.abstraction.Ladder;
import dev.nandi0813.practice.manager.ladder.abstraction.normal.NormalLadder;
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
import java.util.List;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;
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

        profile.setUnrankedLeft(profile.getUnrankedLeft() + i);
    }

    @Override
    public void addPlayerRanked(Player player, int i) {
        Profile profile = ProfileManager.getInstance().getProfile(player);
        if (profile == null) return;

        profile.setRankedLeft(profile.getRankedLeft() + i);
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
        if (!ladder.isRanked()) return -1;

        return profile.getStats().getLadderStat(ladder).getElo();
    }

    @Override
    public int getExperience(Player player) {
        Profile profile = ProfileManager.getInstance().getProfile(player);
        if (profile == null) return -1;

        return profile.getStats().getExperience();
    }

    @Override
    public int getLadderWins(Player player, String ladderName, WeightClass weightClass) {
        Profile profile = ProfileManager.getInstance().getProfile(player);
        if (profile == null) return -1;

        NormalLadder ladder = LadderManager.getInstance().getLadder(ladderName);
        if (ladder == null) return -1;

        LadderStats stats = profile.getStats().getLadderStat(ladder);
        return switch (weightClass) {
            case RANKED -> ladder.isRanked() ? stats.getRankedWins() : -1;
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
            case RANKED -> ladder.isRanked() ? stats.getRankedLosses() : -1;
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
            case RANKED -> ladder.isRanked() ? stats.getRankedBestWinStreak() : -1;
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
        LbSecondaryType secondaryType =
                type == LeaderboardType.WINS ? LbSecondaryType.WIN : LbSecondaryType.valueOf(type.name());
        NormalLadder ladder = null;
        if (ladderName != null) {
            ladder = LadderManager.getInstance().getLadder(ladderName);
            if (ladder == null) return -1;
        }

        Leaderboard leaderboard = LeaderboardManager.getInstance()
                .searchLB(ladder == null ? LbMainType.GLOBAL : LbMainType.LADDER, secondaryType, ladder);
        if (leaderboard == null || leaderboard.getList() == null) return -1;

        int position = 1;
        for (OfflinePlayer entry : leaderboard.getList().keySet()) {
            if (entry.getUniqueId().equals(player.getUniqueId())) return position;
            position++;
        }
        return -1;
    }

    private LadderStats getLadderStats(Player player, String ladderName) {
        Profile profile = ProfileManager.getInstance().getProfile(player);
        if (profile == null) return null;

        NormalLadder ladder = LadderManager.getInstance().getLadder(ladderName);
        if (ladder == null) return null;

        return profile.getStats().getLadderStat(ladder);
    }
}
