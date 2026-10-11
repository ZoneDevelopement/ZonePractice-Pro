package dev.nandi0813.practice;

import dev.nandi0813.api.Enum.DivisionName;
import dev.nandi0813.api.Enum.PlayerState;
import dev.nandi0813.api.Enum.WeightClass;
import dev.nandi0813.api.Interface.CosmeticsRegistry;
import dev.nandi0813.api.Interface.FFA;
import dev.nandi0813.api.Interface.HotbarItemRegistry;
import dev.nandi0813.api.Interface.Party;
import dev.nandi0813.api.Interface.Queue;
import dev.nandi0813.api.Utilities.PlayerNametag;
import dev.nandi0813.api.ZonePracticeApi;
import dev.nandi0813.practice.manager.api.ApiEventUtil;
import dev.nandi0813.practice.manager.api.CosmeticsRegistryImpl;
import dev.nandi0813.practice.manager.api.HotbarItemRegistryImpl;
import dev.nandi0813.practice.manager.fight.event.EventManager;
import dev.nandi0813.practice.manager.fight.ffa.FFAManager;
import dev.nandi0813.practice.manager.fight.match.Match;
import dev.nandi0813.practice.manager.fight.match.MatchManager;
import dev.nandi0813.practice.manager.gui.guis.cosmetics.CosmeticsHubGui;
import dev.nandi0813.practice.manager.inventory.InventoryUtil;
import dev.nandi0813.practice.manager.ladder.LadderManager;
import dev.nandi0813.practice.manager.ladder.abstraction.Ladder;
import dev.nandi0813.practice.manager.ladder.abstraction.normal.NormalLadder;
import dev.nandi0813.practice.manager.party.PartyManager;
import dev.nandi0813.practice.manager.profile.Profile;
import dev.nandi0813.practice.manager.profile.ProfileManager;
import dev.nandi0813.practice.manager.profile.enums.ProfileStatus;
import dev.nandi0813.practice.manager.profile.group.Group;
import dev.nandi0813.practice.manager.profile.statistics.LadderStats;
import dev.nandi0813.practice.manager.queue.QueueManager;
import java.util.List;
import org.bukkit.Bukkit;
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

    private LadderStats getLadderStats(Player player, String ladderName) {
        Profile profile = ProfileManager.getInstance().getProfile(player);
        if (profile == null) return null;

        NormalLadder ladder = LadderManager.getInstance().getLadder(ladderName);
        if (ladder == null) return null;

        return profile.getStats().getLadderStat(ladder);
    }
}
