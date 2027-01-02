package dev.nandi0813.practice.manager.sidebar.adapter;

import dev.nandi0813.practice.ZonePractice;
import dev.nandi0813.practice.manager.arena.ArenaManager;
import dev.nandi0813.practice.manager.backend.ConfigManager;
import dev.nandi0813.practice.manager.backend.LanguageManager;
import dev.nandi0813.practice.manager.fight.event.EventManager;
import dev.nandi0813.practice.manager.fight.event.events.duel.interfaces.DuelEvent;
import dev.nandi0813.practice.manager.fight.event.events.duel.interfaces.DuelFight;
import dev.nandi0813.practice.manager.fight.event.events.ffa.oitc.OITC;
import dev.nandi0813.practice.manager.fight.event.events.ffa.splegg.Splegg;
import dev.nandi0813.practice.manager.fight.event.events.onevsall.juggernaut.Juggernaut;
import dev.nandi0813.practice.manager.fight.event.events.onevsall.tnttag.TNTTag;
import dev.nandi0813.practice.manager.fight.event.interfaces.Event;
import dev.nandi0813.practice.manager.fight.ffa.FFAManager;
import dev.nandi0813.practice.manager.fight.ffa.game.FFA;
import dev.nandi0813.practice.manager.fight.match.Match;
import dev.nandi0813.practice.manager.fight.match.MatchManager;
import dev.nandi0813.practice.manager.fight.match.Round;
import dev.nandi0813.practice.manager.fight.match.enums.TeamEnum;
import dev.nandi0813.practice.manager.fight.match.enums.WeightClass;
import dev.nandi0813.practice.manager.fight.match.type.duel.Duel;
import dev.nandi0813.practice.manager.fight.match.type.partyffa.PartyFFA;
import dev.nandi0813.practice.manager.fight.match.type.playersvsplayers.PlayersVsPlayers;
import dev.nandi0813.practice.manager.fight.match.type.playersvsplayers.partysplit.PartySplit;
import dev.nandi0813.practice.manager.fight.match.type.playersvsplayers.partyvsparty.PartyVsParty;
import dev.nandi0813.practice.manager.fight.match.util.MatchUtil;
import dev.nandi0813.practice.manager.fight.match.util.TeamUtil;
import dev.nandi0813.practice.manager.fight.util.Stats.Statistic;
import dev.nandi0813.practice.manager.inventory.InventoryManager;
import dev.nandi0813.practice.manager.ladder.enums.LadderType;
import dev.nandi0813.practice.manager.ladder.type.Boxing;
import dev.nandi0813.practice.manager.party.Party;
import dev.nandi0813.practice.manager.party.PartyManager;
import dev.nandi0813.practice.manager.profile.Profile;
import dev.nandi0813.practice.manager.profile.ProfileManager;
import dev.nandi0813.practice.manager.profile.group.Group;
import dev.nandi0813.practice.manager.queue.CustomKitQueueManager;
import dev.nandi0813.practice.manager.queue.Queue;
import dev.nandi0813.practice.manager.queue.QueueManager;
import dev.nandi0813.practice.manager.queue.runnables.CustomKitSearchRunnable;
import dev.nandi0813.practice.manager.sidebar.SidebarManager;
import dev.nandi0813.practice.manager.spectator.SpectatorManager;
import dev.nandi0813.practice.util.*;
import dev.nandi0813.practice.util.interfaces.Spectatable;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextReplacementConfig;
import org.bukkit.Bukkit;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.Nullable;

public class PracticeAdapter implements SidebarAdapter {

    private static final String NOT_AVAILABLE = "<red>N/A";

    private static Component replace(Component line, String key, String value) {
        return line.replaceText(TextReplacementConfig.builder()
                .matchLiteral(key)
                .replacement(value)
                .build());
    }

    private static Component replace(Component line, String key, Component value) {
        return line.replaceText(TextReplacementConfig.builder()
                .matchLiteral(key)
                .replacement(value)
                .build());
    }

    private static Component replaceServerCounts(Component line, int inQueue) {
        line = replace(
                line,
                "%onlinePlayers%",
                String.valueOf(Bukkit.getOnlinePlayers().size()));
        line = replace(
                line,
                "%inFightPlayers%",
                String.valueOf(MatchManager.getInstance().getPlayerInMatchSize()));
        return replace(line, "%inQueuePlayer%", String.valueOf(inQueue));
    }

    private static String ladderSidebarPath(YamlConfiguration config, String prefix, Match match) {
        String byName = prefix + match.getLadder().getName().toUpperCase() + "."
                + match.getType().name();
        if (config.isList(byName) && !config.getStringList(byName).isEmpty()) return byName;
        return prefix + match.getLadder().getType().name() + "."
                + match.getType().name();
    }

    @Override
    public Component getTitle(Player player) {
        return PAPIUtil.runThroughFormat(
                player, SidebarManager.getInstance().getConfig().getString("TITLE"));
    }

    @Override
    public List<Component> getLines(Player player) {
        YamlConfiguration config = SidebarManager.getInstance().getConfig();
        List<Component> sidebar = new ArrayList<>();
        Profile profile = ProfileManager.getInstance().getProfile(player);

        switch (profile.getStatus()) {
            case LOBBY, EDITOR, STAFF_MODE, CUSTOM_EDITOR -> buildLobbyLines(player, config, profile, sidebar);
            case QUEUE -> {
                // After a match is found the player leaves the queue but keeps the QUEUE status while
                // waiting for the teleport (e.g. totem animation delay). Fall back to the lobby scoreboard
                // so it doesn't render an empty queue board until the player is teleported into the arena.
                if (!buildQueueLines(player, config, profile, sidebar))
                    buildLobbyLines(player, config, profile, sidebar);
            }
            case MATCH -> buildMatchLines(player, config, sidebar);
            case FFA -> buildFFALines(player, config, sidebar);
            case EVENT -> buildEventLines(player, config, sidebar);
            case SPECTATE -> buildSpectateLines(player, config, sidebar);
        }

        buildFooterLines(player, config, profile, sidebar);
        return sidebar;
    }

    private void buildLobbyLines(Player player, YamlConfiguration config, Profile profile, List<Component> sidebar) {
        Party party = PartyManager.getInstance().getParty(player);

        for (String line : config.getStringList(party == null ? "LOBBY.NORMAL" : "LOBBY.PARTY")) {
            Component component = replaceServerCounts(
                    PAPIUtil.runThroughFormat(player, line),
                    QueueManager.getInstance().getQueues().size());
            if (party != null) {
                component = replace(component, "%partyLeader%", AdapterUtil.getSidebarName(party.getLeader()));
                component =
                        replace(component, "%partyLeaderNameOnly%", AdapterUtil.getSidebarNameOnly(party.getLeader()));
                component = replace(component, "%maxMember%", String.valueOf(party.getMaxPlayerLimit()));
                component = replace(
                        component,
                        "%members%",
                        String.valueOf(party.getMembers().size()));
            }
            sidebar.add(NameFormatUtil.applyDivisionPlaceholders(component, profile));
        }
    }

    private boolean buildQueueLines(Player player, YamlConfiguration config, Profile profile, List<Component> sidebar) {
        Queue queue = QueueManager.getInstance().getQueue(player);
        Event event = EventManager.getInstance().getEventByPlayer(player);
        CustomKitQueueManager.HostedCustomKitQueue hostedCustomKitQueue =
                CustomKitQueueManager.getInstance().getHostedQueue(player);
        CustomKitSearchRunnable customKitJoinSearch =
                CustomKitQueueManager.getInstance().getJoinSearch(player);

        if (queue != null) {
            boolean multiQueue = queue.getQueuedLadders().size() > 1;
            String ladderDisplayName =
                    queue.getLadder() != null ? queue.getLadder().getDisplayName() : "Unknown";
            String multiQueueLabel = "";
            String multiQueueCurrent = "";

            if (multiQueue) {
                multiQueueLabel = ConfigManager.getString("QUEUE.MULTI.SIDEBAR.MULTIPLE-LABEL");
                if (multiQueueLabel.isEmpty()) {
                    multiQueueLabel = LanguageManager.getString("QUEUES.MULTI.SIDEBAR-MULTIPLE");
                }
                if (multiQueueLabel.isEmpty()) {
                    multiQueueLabel = "Multiple Ladders";
                }

                String currentFormat = ConfigManager.getString("QUEUE.MULTI.SIDEBAR.CURRENT-LADDER-FORMAT");
                if (currentFormat.isEmpty()) {
                    currentFormat = "<white>Current: <gold>%ladder%";
                }

                multiQueueCurrent = currentFormat.replace("%ladder%", queue.getCyclingSidebarLadder());
                ladderDisplayName = multiQueueLabel;
            }

            String duelQueuePath = multiQueue && config.isList("LOBBY.DUEL-QUEUE-MULTI")
                    ? "LOBBY.DUEL-QUEUE-MULTI"
                    : "LOBBY.DUEL-QUEUE";
            for (String line : config.getStringList(duelQueuePath)) {
                Component component = replaceServerCounts(
                        PAPIUtil.runThroughFormat(player, line),
                        QueueManager.getInstance().getQueues().size());
                component = replace(
                        component,
                        "%weightClass%",
                        (queue.isRanked() ? WeightClass.RANKED : WeightClass.UNRANKED).getName());
                component = replace(component, "%ladderDisplayName%", Common.deserializeMiniMessage(ladderDisplayName));
                component = replace(component, "%multiQueueLabel%", Common.deserializeMiniMessage(multiQueueLabel));
                component = replace(
                        component, "%multiQueueCurrentLadder%", Common.deserializeMiniMessage(multiQueueCurrent));
                component = replace(component, "%elapsedTime%", queue.getFormattedDuration());
                sidebar.add(NameFormatUtil.applyDivisionPlaceholders(component, profile));
            }
            return true;
        } else if (hostedCustomKitQueue != null || customKitJoinSearch != null) {
            boolean hosting = hostedCustomKitQueue != null;
            for (String line :
                    config.getStringList("LOBBY.CUSTOM-KIT-QUEUE." + (hosting ? "HOSTING" : "JOIN-SEARCH"))) {
                Component component = replaceServerCounts(
                        PAPIUtil.runThroughFormat(player, line),
                        QueueManager.getInstance().getQueues().size()
                                + CustomKitQueueManager.getInstance()
                                        .getHostedQueues()
                                        .size()
                                + CustomKitQueueManager.getInstance()
                                        .getJoinSearches()
                                        .size());
                component = replace(component, "%weightClass%", WeightClass.UNRANKED.getName());
                component = replace(
                        component,
                        "%ladderDisplayName%",
                        hosting ? hostedCustomKitQueue.customLadder().getDisplayName() : "Any Hosted Kit");
                component = replace(
                        component,
                        "%elapsedTime%",
                        (hosting ? hostedCustomKitQueue.getElapsedSeconds() : customKitJoinSearch.getElapsedSeconds())
                                + "s");
                sidebar.add(NameFormatUtil.applyDivisionPlaceholders(component, profile));
            }
            return true;
        } else if (event != null) {
            String timeLeft =
                    event.getQueueRunnable() != null ? event.getQueueRunnable().getFormattedTime() : null;
            for (String line : config.getStringList("LOBBY.EVENT-QUEUE." + (timeLeft != null ? "STARTING" : "IDLE"))) {
                Component component = PAPIUtil.runThroughFormat(player, line);
                component = replace(component, "%eventName%", event.getType().getName());
                component = replace(
                        component, "%maxPlayer%", String.valueOf(event.getType().getMaxPlayer()));
                component = replace(
                        component, "%player%", String.valueOf(event.getPlayers().size()));
                if (timeLeft != null) component = replace(component, "%timeLeft%", timeLeft);
                sidebar.add(NameFormatUtil.applyDivisionPlaceholders(component, profile));
            }
        }
        return false;
    }

    private void buildMatchLines(Player player, YamlConfiguration config, List<Component> sidebar) {
        Match match = MatchManager.getInstance().getLiveMatchByPlayer(player);
        if (match == null) return;

        String path = ladderSidebarPath(config, "MATCH.LADDER.", match);
        boolean ladderLines = config.isList(path) && !config.getStringList(path).isEmpty();

        for (String line : config.getStringList(
                ladderLines ? path : "MATCH." + match.getType().name())) {
            if (ladderLines) line = AdapterUtil.replaceGhastPlaceholders(line, match, player, config);
            Component component =
                    AdapterUtil.replaceMatchPlaceholders(player, PAPIUtil.runThroughFormat(player, line), match);
            sidebar.add(ladderLines ? replaceLadderPlaceholders(component, player, match, config) : component);
        }
    }

    private static Component replaceLadderPlaceholders(
            Component line, Player player, Match match, YamlConfiguration config) {
        boolean boxing = match.getLadder().getType() == LadderType.BOXING;
        boolean bed = MatchUtil.isLadderBedRelated(match.getLadder());
        Round round = match.getCurrentRound();

        switch (match) {
            case Duel duel
            when boxing -> {
                int hits = getHits(match, player);
                int enemyHits = getHits(match, duel.getOppositePlayer(player));
                int overAllHits = hits - enemyHits;
                line = replace(
                        line,
                        "%overAllHits%",
                        ZonePractice.getMiniMessage()
                                .deserialize(overAllHits < 0 ? "<red>" : "<green>")
                                .append(Component.text(overAllHits)));
                line = replace(line, "%hits%", String.valueOf(hits));
                line = replace(line, "%enemyHits%", String.valueOf(enemyHits));
            }
            case Duel duel
            when bed -> {
                TeamEnum team = duel.getTeam(player);
                TeamEnum enemyTeam = duel.getTeam(duel.getOppositePlayer(player));
                line = replace(
                        line, "%playerBedStatus%", Common.deserializeMiniMessage(bedStatus(round, team, config)));
                line = replace(
                        line, "%enemyBedStatus%", Common.deserializeMiniMessage(bedStatus(round, enemyTeam, config)));
            }
            case PartyFFA partyFFA
            when boxing -> {
                for (int i = 1; i <= 3; i++) {
                    Player top = MatchUtil.getBoxingTopPlayer(partyFFA, i);
                    Component notAvailable = ZonePractice.getMiniMessage().deserialize(NOT_AVAILABLE);
                    line = replace(
                            line,
                            "%player" + i + "boxing%",
                            top != null ? AdapterUtil.getSidebarName(top) : notAvailable);
                    line = replace(
                            line,
                            "%player" + i + "boxingHits%",
                            top != null ? Component.text(getHits(match, top)) : notAvailable);
                }
            }
            case PartySplit split
            when boxing -> {
                line = replace(line, "%team1boxingHits%", teamHits(split, TeamEnum.TEAM1));
                line = replace(line, "%team2boxingHits%", teamHits(split, TeamEnum.TEAM2));
            }
            case PartySplit split
            when bed -> {
                line = replace(
                        line,
                        "%team1BedStatus%",
                        Common.deserializeMiniMessage(bedStatus(round, TeamEnum.TEAM1, config)));
                line = replace(
                        line,
                        "%team2BedStatus%",
                        Common.deserializeMiniMessage(bedStatus(round, TeamEnum.TEAM2, config)));
            }
            case PartyVsParty partyVsParty
            when boxing -> {
                TeamEnum team = partyVsParty.getTeam(player);
                line = replace(line, "%partyTeamBoxingHits%", teamHits(partyVsParty, team));
                line = replace(line, "%enemyTeamBoxingHits%", teamHits(partyVsParty, TeamUtil.getOppositeTeam(team)));
            }
            case PartyVsParty partyVsParty
            when bed -> {
                // Unlike the other match types, the configured status is shown as raw text here.
                TeamEnum team = partyVsParty.getTeam(player);
                line = replace(line, "%partyTeamBedStatus%", bedStatus(round, team, config));
                line = replace(line, "%enemyTeamBedStatus%", bedStatus(round, TeamUtil.getOppositeTeam(team), config));
            }
            default -> {}
        }
        return line;
    }

    private static int getHits(Match match, Player player) {
        Statistic statistic = match.getCurrentStat(player);
        return statistic != null ? statistic.getHit() : 0;
    }

    private static String teamHits(PlayersVsPlayers match, TeamEnum team) {
        return String.valueOf(Boxing.getTeamBoxingStrokes(match, match.getTeamPlayers(team)));
    }

    private static String bedStatus(Round round, TeamEnum team, YamlConfiguration config) {
        boolean alive = round != null && round.getBedStatus().get(team);
        return Objects.requireNonNull(config.getString("MATCH.BED-STATUS." + (alive ? "NOT-DESTROYED" : "DESTROYED")));
    }

    private void buildFFALines(Player player, YamlConfiguration config, List<Component> sidebar) {
        FFA ffa = FFAManager.getInstance().getFFAByPlayer(player);
        if (ffa == null) return;

        String path = ffa.getBuildRollback() != null ? "FFA.GAME.BUILD" : "FFA.GAME.NON-BUILD";
        for (String line : config.getStringList(path)) {
            if (!InventoryManager.SPECTATOR_MENU_FFA && line.contains("%spectators%")) continue;
            sidebar.add(AdapterUtil.replaceFFAPlaceholders(player, PAPIUtil.runThroughFormat(player, line), ffa));
        }
    }

    private void buildEventLines(Player player, YamlConfiguration config, List<Component> sidebar) {
        Event event = EventManager.getInstance().getEventByPlayer(player);
        if (event == null) return;

        DuelFight fight = event instanceof DuelEvent duelEvent ? duelEvent.getFight(player) : null;
        boolean waiting = event instanceof DuelEvent && fight == null;

        for (String line : config.getStringList(
                (waiting ? "SPECTATE.EVENT." : "EVENT.") + event.getType().name())) {
            Component component = PAPIUtil.runThroughFormat(player, line);
            if (fight != null) {
                component = replace(component, "%enemy%", AdapterUtil.getSidebarName(fight.getOtherPlayer(player)));
            } else if (event instanceof OITC oitc) {
                Player top = oitc.getHighestPointPlayer();
                component = replace(
                        component,
                        "%topPlayer%",
                        top != null
                                ? AdapterUtil.getSidebarName(top)
                                : ZonePractice.getMiniMessage().deserialize(NOT_AVAILABLE));
            }
            for (Map.Entry<String, String> entry :
                    eventPlaceholders(event, player).entrySet()) {
                component = replace(component, entry.getKey(), entry.getValue());
            }
            sidebar.add(component);
        }
    }

    /** Numbers and times in replacement order. The fighter is null for spectators, who don't get the personal values. */
    private static Map<String, String> eventPlaceholders(Event event, @Nullable Player fighter) {
        String started = String.valueOf(event.getStartPlayerCount());
        String alive = String.valueOf(event.getPlayers().size());
        String time = event.getDurationRunnable().getFormattedTime();

        Map<String, String> values = new LinkedHashMap<>();
        switch (event) {
            case OITC oitc -> {
                Player top = oitc.getHighestPointPlayer();
                values.put(
                        "%topScore%",
                        top != null ? String.valueOf(oitc.getPlayerPoints().get(top)) : "0");
                values.put("%players%", String.valueOf(oitc.getPlayerPoints().size()));
                if (fighter != null)
                    values.put("%lives%", String.valueOf(oitc.getPlayerLives().get(fighter)));
                values.put("%alivePlayers%", alive);
                values.put("%duration%", time);
            }
            case TNTTag tntTag -> {
                values.put(
                        "%explosionTime%",
                        String.valueOf(tntTag.getDurationRunnable().getSeconds()));
                values.put("%alivePlayers%", alive);
            }
            case DuelEvent duelEvent -> {
                values.put("%players%", started);
                values.put("%alivePlayers%", alive);
                values.put("%timeLeft%", time);
                values.put("%round%", String.valueOf(duelEvent.getRound()));
            }
            case Splegg splegg -> {
                values.put("%players%", started);
                values.put("%alivePlayers%", alive);
                values.put("%timeLeft%", time);
                if (fighter != null) {
                    values.put(
                            "%firedEggs%", String.valueOf(splegg.getShotEggs().get(fighter)));
                    values.put(
                            "%brokenBlocks%",
                            String.valueOf(splegg.getShotBlocks().get(fighter)));
                }
            }
            default -> {
                // The juggernaut is not counted as an alive player.
                int excluded = event instanceof Juggernaut ? 1 : 0;
                values.put("%players%", started);
                values.put("%alivePlayers%", String.valueOf(event.getPlayers().size() - excluded));
                values.put("%duration%", time);
            }
        }
        return values;
    }

    private void buildSpectateLines(Player player, YamlConfiguration config, List<Component> sidebar) {
        Spectatable spectatable = SpectatorManager.getInstance().getSpectators().get(player);

        if (spectatable instanceof Match match) {
            buildSpectateMatchLines(player, config, sidebar, match);
        } else if (spectatable instanceof FFA ffa) {
            for (String line : config.getStringList(
                    ffa.getBuildRollback() != null ? "FFA.SPECTATE.BUILD" : "FFA.SPECTATE.NON-BUILD")) {
                sidebar.add(AdapterUtil.replaceFFASpecPlaceholders(PAPIUtil.runThroughFormat(player, line), ffa));
            }
        } else if (spectatable instanceof Event event) {
            buildSpectateEventLines(player, config, sidebar, event);
        }
    }

    private void buildSpectateMatchLines(
            Player player, YamlConfiguration config, List<Component> sidebar, Match match) {
        String path = ladderSidebarPath(config, "SPECTATE.MATCH.LADDER.", match);
        boolean ladderLines = config.isList(path) && !config.getStringList(path).isEmpty();

        for (String line : config.getStringList(
                ladderLines ? path : "SPECTATE.MATCH." + match.getType().name())) {
            if (ladderLines) {
                line = AdapterUtil.replaceGhastPlaceholders(line, match, null, config);
                line = replaceSpectateLadderPlaceholders(line, match, config);
            }
            sidebar.add(AdapterUtil.replaceMatchSpectatePlaceholders(PAPIUtil.runThroughFormat(player, line), match));
        }
    }

    // Spectator values go into the raw line, so MiniMessage and PlaceholderAPI still parse them.
    private static String replaceSpectateLadderPlaceholders(String line, Match match, YamlConfiguration config) {
        boolean boxing = match.getLadder().getType() == LadderType.BOXING;
        boolean bed = MatchUtil.isLadderBedRelated(match.getLadder());
        Round round = match.getCurrentRound();

        switch (match) {
            case Duel duel
            when boxing -> {
                return line.replace("%player1hits%", String.valueOf(getHits(match, duel.getPlayer1())))
                        .replace("%player2hits%", String.valueOf(getHits(match, duel.getPlayer2())));
            }
            case Duel duel
            when bed -> {
                return line.replace("%player1BedStatus%", bedStatus(round, duel.getTeam(duel.getPlayer1()), config))
                        .replace("%player2BedStatus%", bedStatus(round, duel.getTeam(duel.getPlayer2()), config));
            }
            case PartyFFA partyFFA
            when boxing -> {
                for (int i = 1; i <= 3; i++) {
                    Player top = MatchUtil.getBoxingTopPlayer(partyFFA, i);
                    line = line.replace(
                                    "%player" + i + "boxing%",
                                    top != null
                                            ? ZonePractice.getMiniMessage().serialize(AdapterUtil.getSidebarName(top))
                                            : NOT_AVAILABLE)
                            .replace(
                                    "%player" + i + "boxingHits%",
                                    top != null ? String.valueOf(getHits(match, top)) : NOT_AVAILABLE);
                }
                return line;
            }
            case PlayersVsPlayers teams
            when boxing -> {
                return line.replace("%team1boxingHits%", teamHits(teams, TeamEnum.TEAM1))
                        .replace("%team2boxingHits%", teamHits(teams, TeamEnum.TEAM2));
            }
            case PlayersVsPlayers teams
            when bed -> {
                // Only party vs party fails when there is no round yet.
                if (teams instanceof PartyVsParty) Objects.requireNonNull(round);
                return line.replace("%team1BedStatus%", bedStatus(round, TeamEnum.TEAM1, config))
                        .replace("%team2BedStatus%", bedStatus(round, TeamEnum.TEAM2, config));
            }
            default -> {
                return line;
            }
        }
    }

    private void buildSpectateEventLines(
            Player player, YamlConfiguration config, List<Component> sidebar, Event event) {
        for (String line :
                config.getStringList("SPECTATE.EVENT." + event.getType().name())) {
            if (event instanceof OITC oitc) {
                Player top = oitc.getHighestPointPlayer();
                line = line.replace(
                        "%topPlayer%",
                        top != null
                                ? ZonePractice.getMiniMessage().serialize(AdapterUtil.getSidebarName(top))
                                : NOT_AVAILABLE);
            }
            for (Map.Entry<String, String> entry :
                    eventPlaceholders(event, null).entrySet()) {
                line = line.replace(entry.getKey(), entry.getValue());
            }
            sidebar.add(PAPIUtil.runThroughFormat(player, line));
        }
    }

    private void buildFooterLines(Player player, YamlConfiguration config, Profile profile, List<Component> sidebar) {
        Group group = profile.getGroup();
        if (group != null
                && group.getSidebarExtensionRaw() != null
                && !group.getSidebarExtensionRaw().isEmpty()) {
            for (String rawLine : group.getSidebarExtensionRaw()) {
                Component extensionLine = PAPIUtil.runThroughFormat(player, rawLine);
                sidebar.add(NameFormatUtil.applyPlayerPlaceholders(
                        NameFormatUtil.applyDivisionPlaceholders(extensionLine, profile), player.getName()));
            }
        }

        if (player.hasPermission("zpp.admin.scoreboard")) {
            for (String line : config.getStringList("ADMIN-EXTENSION")) {
                line = line.replace("%tps%", String.valueOf(TPSUtil.get1MinTPS()))
                        .replace(
                                "%arenas%",
                                String.valueOf(ArenaManager.getInstance()
                                        .getArenaList()
                                        .size()))
                        .replace(
                                "%enabledArenas%",
                                String.valueOf(ArenaManager.getInstance()
                                                .getEnabledArenas()
                                                .size()
                                        + ArenaManager.getInstance()
                                                .getEnabledFFAArenas()
                                                .size()));
                sidebar.add(PAPIUtil.runThroughFormat(player, line));
            }
        }
    }
}
