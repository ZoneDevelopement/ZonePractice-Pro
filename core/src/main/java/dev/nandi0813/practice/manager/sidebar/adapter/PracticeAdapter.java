package dev.nandi0813.practice.manager.sidebar.adapter;

import dev.nandi0813.api.Enum.NameLocation;
import dev.nandi0813.practice.ZonePractice;
import dev.nandi0813.practice.manager.api.NameDecorationRegistryImpl;
import dev.nandi0813.practice.manager.arena.ArenaManager;
import dev.nandi0813.practice.manager.backend.ConfigManager;
import dev.nandi0813.practice.manager.backend.LanguageManager;
import dev.nandi0813.practice.manager.fight.event.EventManager;
import dev.nandi0813.practice.manager.fight.event.events.duel.interfaces.DuelEvent;
import dev.nandi0813.practice.manager.fight.event.events.duel.interfaces.DuelFight;
import dev.nandi0813.practice.manager.fight.event.events.ffa.lms.LMS;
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
import dev.nandi0813.practice.manager.fight.match.type.playersvsplayers.partysplit.PartySplit;
import dev.nandi0813.practice.manager.fight.match.type.playersvsplayers.partyvsparty.PartyVsParty;
import dev.nandi0813.practice.manager.fight.match.util.MatchUtil;
import dev.nandi0813.practice.manager.fight.match.util.TeamUtil;
import dev.nandi0813.practice.manager.fight.util.Stats.Statistic;
import dev.nandi0813.practice.manager.inventory.InventoryManager;
import dev.nandi0813.practice.manager.ladder.abstraction.Ladder;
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
import java.util.List;
import java.util.Objects;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextReplacementConfig;
import org.bukkit.Bukkit;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;

public class PracticeAdapter implements SidebarAdapter {

    private static String fallbackToZero(String value) {
        return value != null ? value : "0";
    }

    private static Component displayName(Player target) {
        Profile targetProfile = ProfileManager.getInstance().getProfile(target);
        if (targetProfile == null) {
            return Component.text(target.getName());
        }

        // Read the SIDEBAR-NAME-FORMAT config option to determine how names should be displayed.
        String format = SidebarManager.getInstance().getConfig().getString("SIDEBAR-NAME-FORMAT", "PREFIX_NAME_SUFFIX");
        Component name = switch (format.toUpperCase()) {
            case "NAME_ONLY" -> NameFormatUtil.resolveName(targetProfile, target.getName(), target, null);
            case "PREFIX_NAME" ->
                NameFormatUtil.resolvePrefix(targetProfile, target)
                        .append(NameFormatUtil.resolveName(
                                targetProfile,
                                target.getName(),
                                target,
                                NameFormatUtil.extractTrailingColor(
                                        NameFormatUtil.resolvePrefix(targetProfile, target))));
            case "NAME_SUFFIX" ->
                NameFormatUtil.resolveName(targetProfile, target.getName(), target, null)
                        .append(NameFormatUtil.resolveSuffix(targetProfile, target));
            default -> NameFormatUtil.resolveFullName(targetProfile, target, target.getName());
        };
        return NameDecorationRegistryImpl.getInstance().decorate(target, NameLocation.SIDEBAR, name);
    }

    private static Component parseColoredText(String text) {
        if (text == null || text.isEmpty()) {
            return Component.empty();
        }

        return Common.deserializeMiniMessage(text);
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

        if (party == null) {
            for (String line : config.getStringList("LOBBY.NORMAL")) {
                Component component = PAPIUtil.runThroughFormat(player, line)
                        .replaceText(TextReplacementConfig.builder()
                                .match("%onlinePlayers%")
                                .replacement(
                                        String.valueOf(Bukkit.getOnlinePlayers().size()))
                                .build())
                        .replaceText(TextReplacementConfig.builder()
                                .match("%inFightPlayers%")
                                .replacement(String.valueOf(
                                        MatchManager.getInstance().getPlayerInMatchSize()))
                                .build())
                        .replaceText(TextReplacementConfig.builder()
                                .match("%inQueuePlayer%")
                                .replacement(String.valueOf(
                                        QueueManager.getInstance().getQueues().size()))
                                .build())
                        .replaceText(TextReplacementConfig.builder()
                                .match("%division%")
                                .replacement(
                                        profile.getStats().getDivision() != null
                                                ? profile.getStats()
                                                        .getDivision()
                                                        .getComponentFullName()
                                                : Component.empty())
                                .build())
                        .replaceText(TextReplacementConfig.builder()
                                .match("%division_short%")
                                .replacement(
                                        profile.getStats().getDivision() != null
                                                ? profile.getStats()
                                                        .getDivision()
                                                        .getComponentShortName()
                                                : Component.empty())
                                .build());
                sidebar.add(component);
            }
        } else {
            for (String line : config.getStringList("LOBBY.PARTY")) {
                Component component = PAPIUtil.runThroughFormat(player, line)
                        .replaceText(TextReplacementConfig.builder()
                                .match("%onlinePlayers%")
                                .replacement(
                                        String.valueOf(Bukkit.getOnlinePlayers().size()))
                                .build())
                        .replaceText(TextReplacementConfig.builder()
                                .match("%inFightPlayers%")
                                .replacement(String.valueOf(
                                        MatchManager.getInstance().getPlayerInMatchSize()))
                                .build())
                        .replaceText(TextReplacementConfig.builder()
                                .match("%inQueuePlayer%")
                                .replacement(String.valueOf(
                                        QueueManager.getInstance().getQueues().size()))
                                .build())
                        .replaceText(TextReplacementConfig.builder()
                                .match("%partyLeader%")
                                .replacement(displayName(party.getLeader()))
                                .build())
                        .replaceText(TextReplacementConfig.builder()
                                .match("%partyLeaderNameOnly%")
                                .replacement(AdapterUtil.getSidebarNameOnly(party.getLeader()))
                                .build())
                        .replaceText(TextReplacementConfig.builder()
                                .match("%maxMember%")
                                .replacement(String.valueOf(party.getMaxPlayerLimit()))
                                .build())
                        .replaceText(TextReplacementConfig.builder()
                                .match("%members%")
                                .replacement(String.valueOf(party.getMembers().size()))
                                .build())
                        .replaceText(TextReplacementConfig.builder()
                                .match("%division%")
                                .replacement(
                                        profile.getStats().getDivision() != null
                                                ? profile.getStats()
                                                        .getDivision()
                                                        .getComponentFullName()
                                                : Component.empty())
                                .build())
                        .replaceText(TextReplacementConfig.builder()
                                .match("%division_short%")
                                .replacement(
                                        profile.getStats().getDivision() != null
                                                ? profile.getStats()
                                                        .getDivision()
                                                        .getComponentShortName()
                                                : Component.empty())
                                .build());
                sidebar.add(component);
            }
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
                sidebar.add(PAPIUtil.runThroughFormat(player, line)
                        .replaceText(TextReplacementConfig.builder()
                                .match("%onlinePlayers%")
                                .replacement(
                                        String.valueOf(Bukkit.getOnlinePlayers().size()))
                                .build())
                        .replaceText(TextReplacementConfig.builder()
                                .match("%inFightPlayers%")
                                .replacement(String.valueOf(
                                        MatchManager.getInstance().getPlayerInMatchSize()))
                                .build())
                        .replaceText(TextReplacementConfig.builder()
                                .match("%inQueuePlayer%")
                                .replacement(String.valueOf(
                                        QueueManager.getInstance().getQueues().size()))
                                .build())
                        .replaceText(TextReplacementConfig.builder()
                                .match("%weightClass%")
                                .replacement(
                                        queue.isRanked()
                                                ? WeightClass.RANKED.getName()
                                                : WeightClass.UNRANKED.getName())
                                .build())
                        .replaceText(TextReplacementConfig.builder()
                                .match("%ladderDisplayName%")
                                .replacement(parseColoredText(ladderDisplayName))
                                .build())
                        .replaceText(TextReplacementConfig.builder()
                                .match("%multiQueueLabel%")
                                .replacement(parseColoredText(multiQueueLabel))
                                .build())
                        .replaceText(TextReplacementConfig.builder()
                                .match("%multiQueueCurrentLadder%")
                                .replacement(parseColoredText(multiQueueCurrent))
                                .build())
                        .replaceText(TextReplacementConfig.builder()
                                .match("%elapsedTime%")
                                .replacement(queue.getFormattedDuration())
                                .build())
                        .replaceText(TextReplacementConfig.builder()
                                .match("%division%")
                                .replacement(
                                        profile.getStats().getDivision() != null
                                                ? profile.getStats()
                                                        .getDivision()
                                                        .getComponentFullName()
                                                : Component.empty())
                                .build())
                        .replaceText(TextReplacementConfig.builder()
                                .match("%division_short%")
                                .replacement(
                                        profile.getStats().getDivision() != null
                                                ? profile.getStats()
                                                        .getDivision()
                                                        .getComponentShortName()
                                                : Component.empty())
                                .build()));
            }
            return true;
        } else if (hostedCustomKitQueue != null) {
            for (String line : config.getStringList("LOBBY.CUSTOM-KIT-QUEUE.HOSTING")) {
                sidebar.add(PAPIUtil.runThroughFormat(player, line)
                        .replaceText(TextReplacementConfig.builder()
                                .match("%onlinePlayers%")
                                .replacement(
                                        String.valueOf(Bukkit.getOnlinePlayers().size()))
                                .build())
                        .replaceText(TextReplacementConfig.builder()
                                .match("%inFightPlayers%")
                                .replacement(String.valueOf(
                                        MatchManager.getInstance().getPlayerInMatchSize()))
                                .build())
                        .replaceText(TextReplacementConfig.builder()
                                .match("%inQueuePlayer%")
                                .replacement(String.valueOf(
                                        QueueManager.getInstance().getQueues().size()
                                                + CustomKitQueueManager.getInstance()
                                                        .getHostedQueues()
                                                        .size()
                                                + CustomKitQueueManager.getInstance()
                                                        .getJoinSearches()
                                                        .size()))
                                .build())
                        .replaceText(TextReplacementConfig.builder()
                                .match("%weightClass%")
                                .replacement(WeightClass.UNRANKED.getName())
                                .build())
                        .replaceText(TextReplacementConfig.builder()
                                .match("%ladderDisplayName%")
                                .replacement(hostedCustomKitQueue.customLadder().getDisplayName())
                                .build())
                        .replaceText(TextReplacementConfig.builder()
                                .match("%elapsedTime%")
                                .replacement(hostedCustomKitQueue.getElapsedSeconds() + "s")
                                .build())
                        .replaceText(TextReplacementConfig.builder()
                                .match("%division%")
                                .replacement(
                                        profile.getStats().getDivision() != null
                                                ? profile.getStats()
                                                        .getDivision()
                                                        .getComponentFullName()
                                                : Component.empty())
                                .build())
                        .replaceText(TextReplacementConfig.builder()
                                .match("%division_short%")
                                .replacement(
                                        profile.getStats().getDivision() != null
                                                ? profile.getStats()
                                                        .getDivision()
                                                        .getComponentShortName()
                                                : Component.empty())
                                .build()));
            }
            return true;
        } else if (customKitJoinSearch != null) {
            for (String line : config.getStringList("LOBBY.CUSTOM-KIT-QUEUE.JOIN-SEARCH")) {
                sidebar.add(PAPIUtil.runThroughFormat(player, line)
                        .replaceText(TextReplacementConfig.builder()
                                .match("%onlinePlayers%")
                                .replacement(
                                        String.valueOf(Bukkit.getOnlinePlayers().size()))
                                .build())
                        .replaceText(TextReplacementConfig.builder()
                                .match("%inFightPlayers%")
                                .replacement(String.valueOf(
                                        MatchManager.getInstance().getPlayerInMatchSize()))
                                .build())
                        .replaceText(TextReplacementConfig.builder()
                                .match("%inQueuePlayer%")
                                .replacement(String.valueOf(
                                        QueueManager.getInstance().getQueues().size()
                                                + CustomKitQueueManager.getInstance()
                                                        .getHostedQueues()
                                                        .size()
                                                + CustomKitQueueManager.getInstance()
                                                        .getJoinSearches()
                                                        .size()))
                                .build())
                        .replaceText(TextReplacementConfig.builder()
                                .match("%weightClass%")
                                .replacement(WeightClass.UNRANKED.getName())
                                .build())
                        .replaceText(TextReplacementConfig.builder()
                                .match("%ladderDisplayName%")
                                .replacement("Any Hosted Kit")
                                .build())
                        .replaceText(TextReplacementConfig.builder()
                                .match("%elapsedTime%")
                                .replacement(customKitJoinSearch.getElapsedSeconds() + "s")
                                .build())
                        .replaceText(TextReplacementConfig.builder()
                                .match("%division%")
                                .replacement(
                                        profile.getStats().getDivision() != null
                                                ? profile.getStats()
                                                        .getDivision()
                                                        .getComponentFullName()
                                                : Component.empty())
                                .build())
                        .replaceText(TextReplacementConfig.builder()
                                .match("%division_short%")
                                .replacement(
                                        profile.getStats().getDivision() != null
                                                ? profile.getStats()
                                                        .getDivision()
                                                        .getComponentShortName()
                                                : Component.empty())
                                .build()));
            }
            return true;
        } else if (event != null) {
            String eventQueueTimeLeft =
                    event.getQueueRunnable() != null ? event.getQueueRunnable().getFormattedTime() : null;

            if (eventQueueTimeLeft != null) {
                for (String line : config.getStringList("LOBBY.EVENT-QUEUE.STARTING")) {
                    sidebar.add(PAPIUtil.runThroughFormat(player, line)
                            .replaceText(TextReplacementConfig.builder()
                                    .match("%eventName%")
                                    .replacement(event.getType().getName())
                                    .build())
                            .replaceText(TextReplacementConfig.builder()
                                    .match("%maxPlayer%")
                                    .replacement(String.valueOf(event.getType().getMaxPlayer()))
                                    .build())
                            .replaceText(TextReplacementConfig.builder()
                                    .match("%player%")
                                    .replacement(
                                            String.valueOf(event.getPlayers().size()))
                                    .build())
                            .replaceText(TextReplacementConfig.builder()
                                    .match("%timeLeft%")
                                    .replacement(fallbackToZero(eventQueueTimeLeft))
                                    .build())
                            .replaceText(TextReplacementConfig.builder()
                                    .match("%division%")
                                    .replacement(
                                            profile.getStats().getDivision() != null
                                                    ? profile.getStats()
                                                            .getDivision()
                                                            .getComponentFullName()
                                                    : Component.empty())
                                    .build())
                            .replaceText(TextReplacementConfig.builder()
                                    .match("%division_short%")
                                    .replacement(
                                            profile.getStats().getDivision() != null
                                                    ? profile.getStats()
                                                            .getDivision()
                                                            .getComponentShortName()
                                                    : Component.empty())
                                    .build()));
                }
            } else {
                for (String line : config.getStringList("LOBBY.EVENT-QUEUE.IDLE")) {
                    sidebar.add(PAPIUtil.runThroughFormat(player, line)
                            .replaceText(TextReplacementConfig.builder()
                                    .match("%eventName%")
                                    .replacement(event.getType().getName())
                                    .build())
                            .replaceText(TextReplacementConfig.builder()
                                    .match("%maxPlayer%")
                                    .replacement(String.valueOf(event.getType().getMaxPlayer()))
                                    .build())
                            .replaceText(TextReplacementConfig.builder()
                                    .match("%player%")
                                    .replacement(
                                            String.valueOf(event.getPlayers().size()))
                                    .build())
                            .replaceText(TextReplacementConfig.builder()
                                    .match("%division%")
                                    .replacement(
                                            profile.getStats().getDivision() != null
                                                    ? profile.getStats()
                                                            .getDivision()
                                                            .getComponentFullName()
                                                    : Component.empty())
                                    .build())
                            .replaceText(TextReplacementConfig.builder()
                                    .match("%division_short%")
                                    .replacement(
                                            profile.getStats().getDivision() != null
                                                    ? profile.getStats()
                                                            .getDivision()
                                                            .getComponentShortName()
                                                    : Component.empty())
                                    .build()));
                }
            }
        }
        return false;
    }

    private void buildMatchLines(Player player, YamlConfiguration config, List<Component> sidebar) {
        Match match = MatchManager.getInstance().getLiveMatchByPlayer(player);
        if (match == null) return;

        Ladder ladder = match.getLadder();
        LadderType ladderType = ladder.getType();

        String path = ladderSidebarPath(config, "MATCH.LADDER.", match);
        List<String> configLines = config.getStringList(path);
        boolean useLadderSpecificConfig = config.isList(path) && !configLines.isEmpty();

        if (useLadderSpecificConfig) {
            switch (match.getType()) {
                case DUEL -> buildDuelMatchLines(player, config, sidebar, match, ladderType, path);
                case PARTY_FFA -> buildPartyFFAMatchLines(player, config, sidebar, match, ladderType, path);
                case PARTY_SPLIT -> buildPartySplitMatchLines(player, config, sidebar, match, ladderType, path);
                case PARTY_VS_PARTY -> buildPartyVsPartyMatchLines(player, config, sidebar, match, ladderType, path);
                case BOT -> {
                    for (String line : configLines) {
                        line = AdapterUtil.replaceGhastPlaceholders(line, match, player, config);
                        sidebar.add(AdapterUtil.replaceMatchPlaceholders(
                                player, PAPIUtil.runThroughFormat(player, line), match));
                    }
                }
            }
        } else {
            for (String line : config.getStringList("MATCH." + match.getType().name())) {
                sidebar.add(
                        AdapterUtil.replaceMatchPlaceholders(player, PAPIUtil.runThroughFormat(player, line), match));
            }
        }
    }

    private void buildDuelMatchLines(
            Player player,
            YamlConfiguration config,
            List<Component> sidebar,
            Match match,
            LadderType ladderType,
            String path) {
        Duel duel = (Duel) match;
        Round round = duel.getCurrentRound();
        Player enemy = duel.getOppositePlayer(player);

        for (String line : config.getStringList(path)) {
            line = AdapterUtil.replaceGhastPlaceholders(line, match, player, config);
            Component component =
                    AdapterUtil.replaceMatchPlaceholders(player, PAPIUtil.runThroughFormat(player, line), duel);

            switch (ladderType) {
                case BOXING:
                    int playerHits = match.getCurrentStat(player) != null
                            ? match.getCurrentStat(player).getHit()
                            : 0;
                    int enemyHits = match.getCurrentStat(enemy) != null
                            ? match.getCurrentStat(enemy).getHit()
                            : 0;
                    int overAllHits = playerHits - enemyHits;

                    component = component
                            .replaceText(TextReplacementConfig.builder()
                                    .matchLiteral("%overAllHits%")
                                    .replacement(ZonePractice.getMiniMessage()
                                            .deserialize((overAllHits < 0 ? "<red>" : "<green>"))
                                            .append(Component.text(overAllHits)))
                                    .build())
                            .replaceText(TextReplacementConfig.builder()
                                    .matchLiteral("%hits%")
                                    .replacement(String.valueOf(playerHits))
                                    .build())
                            .replaceText(TextReplacementConfig.builder()
                                    .matchLiteral("%enemyHits%")
                                    .replacement(String.valueOf(enemyHits))
                                    .build());
                    break;
                case BEDWARS:
                case FIREBALL_FIGHT:
                case MLG_RUSH:
                    component = component
                            .replaceText(TextReplacementConfig.builder()
                                    .matchLiteral("%playerBedStatus%")
                                    .replacement(ZonePractice.getMiniMessage()
                                            .deserialize(StringUtil.legacyToMiniMessage(Objects.requireNonNull(
                                                    round != null
                                                                    && round.getBedStatus()
                                                                            .get(duel.getTeam(player))
                                                            ? config.getString("MATCH.BED-STATUS.NOT-DESTROYED")
                                                            : config.getString("MATCH.BED-STATUS.DESTROYED")))))
                                    .build())
                            .replaceText(TextReplacementConfig.builder()
                                    .matchLiteral("%enemyBedStatus%")
                                    .replacement(ZonePractice.getMiniMessage()
                                            .deserialize(StringUtil.legacyToMiniMessage(Objects.requireNonNull(
                                                    round != null
                                                                    && round.getBedStatus()
                                                                            .get(duel.getTeam(enemy))
                                                            ? config.getString("MATCH.BED-STATUS.NOT-DESTROYED")
                                                            : config.getString("MATCH.BED-STATUS.DESTROYED")))))
                                    .build());
                    break;
            }

            sidebar.add(component);
        }
    }

    private void buildPartyFFAMatchLines(
            Player player,
            YamlConfiguration config,
            List<Component> sidebar,
            Match match,
            LadderType ladderType,
            String path) {
        PartyFFA partyFFA = (PartyFFA) match;

        for (String line : config.getStringList(path)) {
            line = AdapterUtil.replaceGhastPlaceholders(line, match, player, config);
            Component component =
                    AdapterUtil.replaceMatchPlaceholders(player, PAPIUtil.runThroughFormat(player, line), partyFFA);

            if (ladderType == LadderType.BOXING) {
                for (int i = 1; i <= 3; i++) {
                    Player topPlayer = MatchUtil.getBoxingTopPlayer(partyFFA, i);
                    Component playerName = topPlayer != null
                            ? displayName(topPlayer)
                            : ZonePractice.getMiniMessage().deserialize("<red>N/A");
                    Component playerHits = topPlayer != null && match.getCurrentStat(topPlayer) != null
                            ? Component.text(match.getCurrentStat(topPlayer).getHit())
                            : ZonePractice.getMiniMessage().deserialize("<red>N/A");

                    component = component
                            .replaceText(TextReplacementConfig.builder()
                                    .matchLiteral("%player" + i + "boxing%")
                                    .replacement(playerName)
                                    .build())
                            .replaceText(TextReplacementConfig.builder()
                                    .matchLiteral("%player" + i + "boxingHits%")
                                    .replacement(playerHits)
                                    .build());
                }
            }

            sidebar.add(component);
        }
    }

    private void buildPartySplitMatchLines(
            Player player,
            YamlConfiguration config,
            List<Component> sidebar,
            Match match,
            LadderType ladderType,
            String path) {
        PartySplit partySplit = (PartySplit) match;
        Round round = partySplit.getCurrentRound();

        for (String line : config.getStringList(path)) {
            line = AdapterUtil.replaceGhastPlaceholders(line, match, player, config);
            Component component =
                    AdapterUtil.replaceMatchPlaceholders(player, PAPIUtil.runThroughFormat(player, line), partySplit);

            component = switch (ladderType) {
                case BOXING ->
                    component
                            .replaceText(TextReplacementConfig.builder()
                                    .matchLiteral("%team1boxingHits%")
                                    .replacement(String.valueOf(Boxing.getTeamBoxingStrokes(
                                            match, partySplit.getTeamPlayers(TeamEnum.TEAM1))))
                                    .build())
                            .replaceText(TextReplacementConfig.builder()
                                    .matchLiteral("%team2boxingHits%")
                                    .replacement(String.valueOf(Boxing.getTeamBoxingStrokes(
                                            match, partySplit.getTeamPlayers(TeamEnum.TEAM2))))
                                    .build());
                case BEDWARS, FIREBALL_FIGHT, MLG_RUSH ->
                    component
                            .replaceText(TextReplacementConfig.builder()
                                    .matchLiteral("%team1BedStatus%")
                                    .replacement(ZonePractice.getMiniMessage()
                                            .deserialize(StringUtil.legacyToMiniMessage(Objects.requireNonNull(
                                                    round != null
                                                                    && round.getBedStatus()
                                                                            .get(TeamEnum.TEAM1)
                                                            ? config.getString("MATCH.BED-STATUS.NOT-DESTROYED")
                                                            : config.getString("MATCH.BED-STATUS.DESTROYED")))))
                                    .build())
                            .replaceText(TextReplacementConfig.builder()
                                    .matchLiteral("%team2BedStatus%")
                                    .replacement(ZonePractice.getMiniMessage()
                                            .deserialize(StringUtil.legacyToMiniMessage(Objects.requireNonNull(
                                                    round != null
                                                                    && round.getBedStatus()
                                                                            .get(TeamEnum.TEAM2)
                                                            ? config.getString("MATCH.BED-STATUS.NOT-DESTROYED")
                                                            : config.getString("MATCH.BED-STATUS.DESTROYED")))))
                                    .build());
                default -> component;
            };

            sidebar.add(component);
        }
    }

    private void buildPartyVsPartyMatchLines(
            Player player,
            YamlConfiguration config,
            List<Component> sidebar,
            Match match,
            LadderType ladderType,
            String path) {
        PartyVsParty partyVsParty = (PartyVsParty) match;
        Round round = partyVsParty.getCurrentRound();
        TeamEnum team = partyVsParty.getTeam(player);
        TeamEnum enemyTeam = TeamUtil.getOppositeTeam(team);

        for (String line : config.getStringList(path)) {
            line = AdapterUtil.replaceGhastPlaceholders(line, match, player, config);
            Component component =
                    AdapterUtil.replaceMatchPlaceholders(player, PAPIUtil.runThroughFormat(player, line), partyVsParty);

            component = switch (ladderType) {
                case BOXING ->
                    component
                            .replaceText(TextReplacementConfig.builder()
                                    .matchLiteral("%partyTeamBoxingHits%")
                                    .replacement(String.valueOf(
                                            Boxing.getTeamBoxingStrokes(match, partyVsParty.getTeamPlayers(team))))
                                    .build())
                            .replaceText(TextReplacementConfig.builder()
                                    .matchLiteral("%enemyTeamBoxingHits%")
                                    .replacement(String.valueOf(
                                            Boxing.getTeamBoxingStrokes(match, partyVsParty.getTeamPlayers(enemyTeam))))
                                    .build());
                case BEDWARS, FIREBALL_FIGHT, MLG_RUSH ->
                    component
                            .replaceText(TextReplacementConfig.builder()
                                    .matchLiteral("%partyTeamBedStatus%")
                                    .replacement(Objects.requireNonNull(
                                            round != null
                                                            && round.getBedStatus()
                                                                    .get(team)
                                                    ? config.getString("MATCH.BED-STATUS.NOT-DESTROYED")
                                                    : config.getString("MATCH.BED-STATUS.DESTROYED")))
                                    .build())
                            .replaceText(TextReplacementConfig.builder()
                                    .matchLiteral("%enemyTeamBedStatus%")
                                    .replacement(Objects.requireNonNull(
                                            round != null
                                                            && round.getBedStatus()
                                                                    .get(enemyTeam)
                                                    ? config.getString("MATCH.BED-STATUS.NOT-DESTROYED")
                                                    : config.getString("MATCH.BED-STATUS.DESTROYED")))
                                    .build());
                default -> component;
            };

            sidebar.add(component);
        }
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

        String path = "EVENT." + event.getType().name().toUpperCase();
        switch (event.getType()) {
            case LMS -> {
                LMS lms = (LMS) event;
                for (String line : config.getStringList(path)) {
                    sidebar.add(PAPIUtil.runThroughFormat(player, line)
                            .replaceText(TextReplacementConfig.builder()
                                    .matchLiteral("%players%")
                                    .replacement(String.valueOf(lms.getStartPlayerCount()))
                                    .build())
                            .replaceText(TextReplacementConfig.builder()
                                    .matchLiteral("%alivePlayers%")
                                    .replacement(String.valueOf(lms.getPlayers().size()))
                                    .build())
                            .replaceText(TextReplacementConfig.builder()
                                    .matchLiteral("%duration%")
                                    .replacement(lms.getDurationRunnable().getFormattedTime())
                                    .build()));
                }
            }
            case OITC -> {
                OITC oitc = (OITC) event;
                Player highestPointPlayer = oitc.getHighestPointPlayer();
                Component topPlayerName = highestPointPlayer != null
                        ? displayName(highestPointPlayer)
                        : ZonePractice.getMiniMessage().deserialize("<red>N/A");
                String topPlayerScore = highestPointPlayer != null
                        ? String.valueOf(oitc.getPlayerPoints().get(highestPointPlayer))
                        : "0";

                for (String line : config.getStringList(path)) {
                    sidebar.add(PAPIUtil.runThroughFormat(player, line)
                            .replaceText(TextReplacementConfig.builder()
                                    .matchLiteral("%topPlayer%")
                                    .replacement(topPlayerName)
                                    .build())
                            .replaceText(TextReplacementConfig.builder()
                                    .matchLiteral("%topScore%")
                                    .replacement(topPlayerScore)
                                    .build())
                            .replaceText(TextReplacementConfig.builder()
                                    .matchLiteral("%players%")
                                    .replacement(String.valueOf(
                                            oitc.getPlayerPoints().size()))
                                    .build())
                            .replaceText(TextReplacementConfig.builder()
                                    .matchLiteral("%lives%")
                                    .replacement(
                                            String.valueOf(oitc.getPlayerLives().get(player)))
                                    .build())
                            .replaceText(TextReplacementConfig.builder()
                                    .matchLiteral("%alivePlayers%")
                                    .replacement(
                                            String.valueOf(oitc.getPlayers().size()))
                                    .build())
                            .replaceText(TextReplacementConfig.builder()
                                    .matchLiteral("%duration%")
                                    .replacement(oitc.getDurationRunnable().getFormattedTime())
                                    .build()));
                }
            }
            case TNTTAG -> {
                TNTTag tntTag = (TNTTag) event;
                for (String line : config.getStringList(path)) {
                    sidebar.add(PAPIUtil.runThroughFormat(player, line)
                            .replaceText(TextReplacementConfig.builder()
                                    .matchLiteral("%explosionTime%")
                                    .replacement(
                                            tntTag.getDurationRunnable() != null
                                                    ? String.valueOf(tntTag.getDurationRunnable()
                                                            .getSeconds())
                                                    : "0")
                                    .build())
                            .replaceText(TextReplacementConfig.builder()
                                    .matchLiteral("%alivePlayers%")
                                    .replacement(
                                            String.valueOf(tntTag.getPlayers().size()))
                                    .build()));
                }
            }
            case BRACKETS, SUMO -> {
                DuelEvent duelEvent = (DuelEvent) event;
                DuelFight bracketFight = duelEvent.getFight(player);
                if (bracketFight != null) {
                    for (String line : config.getStringList(path)) {
                        sidebar.add(PAPIUtil.runThroughFormat(player, line)
                                .replaceText(TextReplacementConfig.builder()
                                        .matchLiteral("%enemy%")
                                        .replacement(displayName(bracketFight.getOtherPlayer(player)))
                                        .build())
                                .replaceText(TextReplacementConfig.builder()
                                        .matchLiteral("%players%")
                                        .replacement(String.valueOf(duelEvent.getStartPlayerCount()))
                                        .build())
                                .replaceText(TextReplacementConfig.builder()
                                        .matchLiteral("%alivePlayers%")
                                        .replacement(String.valueOf(
                                                duelEvent.getPlayers().size()))
                                        .build())
                                .replaceText(TextReplacementConfig.builder()
                                        .matchLiteral("%timeLeft%")
                                        .replacement(
                                                duelEvent.getDurationRunnable() != null
                                                        ? duelEvent
                                                                .getDurationRunnable()
                                                                .getFormattedTime()
                                                        : "0")
                                        .build())
                                .replaceText(TextReplacementConfig.builder()
                                        .matchLiteral("%round%")
                                        .replacement(String.valueOf(duelEvent.getRound()))
                                        .build()));
                    }
                } else {
                    for (String line : config.getStringList("SPECTATE." + path)) {
                        sidebar.add(PAPIUtil.runThroughFormat(player, line)
                                .replaceText(TextReplacementConfig.builder()
                                        .matchLiteral("%players%")
                                        .replacement(String.valueOf(duelEvent.getStartPlayerCount()))
                                        .build())
                                .replaceText(TextReplacementConfig.builder()
                                        .matchLiteral("%alivePlayers%")
                                        .replacement(String.valueOf(
                                                duelEvent.getPlayers().size()))
                                        .build())
                                .replaceText(TextReplacementConfig.builder()
                                        .matchLiteral("%timeLeft%")
                                        .replacement(
                                                duelEvent.getDurationRunnable() != null
                                                        ? duelEvent
                                                                .getDurationRunnable()
                                                                .getFormattedTime()
                                                        : "0")
                                        .build())
                                .replaceText(TextReplacementConfig.builder()
                                        .matchLiteral("%round%")
                                        .replacement(String.valueOf(duelEvent.getRound()))
                                        .build()));
                    }
                }
            }
            case SPLEGG -> {
                Splegg splegg = (Splegg) event;
                for (String line : config.getStringList(path)) {
                    sidebar.add(PAPIUtil.runThroughFormat(player, line)
                            .replaceText(TextReplacementConfig.builder()
                                    .matchLiteral("%players%")
                                    .replacement(String.valueOf(splegg.getStartPlayerCount()))
                                    .build())
                            .replaceText(TextReplacementConfig.builder()
                                    .matchLiteral("%alivePlayers%")
                                    .replacement(
                                            String.valueOf(splegg.getPlayers().size()))
                                    .build())
                            .replaceText(TextReplacementConfig.builder()
                                    .matchLiteral("%timeLeft%")
                                    .replacement(
                                            splegg.getDurationRunnable() != null
                                                    ? splegg.getDurationRunnable()
                                                            .getFormattedTime()
                                                    : "0")
                                    .build())
                            .replaceText(TextReplacementConfig.builder()
                                    .matchLiteral("%firedEggs%")
                                    .replacement(
                                            String.valueOf(splegg.getShotEggs().get(player)))
                                    .build())
                            .replaceText(TextReplacementConfig.builder()
                                    .matchLiteral("%brokenBlocks%")
                                    .replacement(String.valueOf(
                                            splegg.getShotBlocks().get(player)))
                                    .build()));
                }
            }
            case JUGGERNAUT -> {
                Juggernaut juggernaut = (Juggernaut) event;
                for (String line : config.getStringList(path)) {
                    sidebar.add(PAPIUtil.runThroughFormat(player, line)
                            .replaceText(TextReplacementConfig.builder()
                                    .matchLiteral("%players%")
                                    .replacement(String.valueOf(juggernaut.getStartPlayerCount()))
                                    .build())
                            .replaceText(TextReplacementConfig.builder()
                                    .matchLiteral("%alivePlayers%")
                                    .replacement(String.valueOf(
                                            juggernaut.getPlayers().size() - 1))
                                    .build())
                            .replaceText(TextReplacementConfig.builder()
                                    .matchLiteral("%duration%")
                                    .replacement(
                                            juggernaut.getDurationRunnable().getFormattedTime())
                                    .build()));
                }
            }
        }
    }

    private void buildSpectateLines(Player player, YamlConfiguration config, List<Component> sidebar) {
        Spectatable spectatable = SpectatorManager.getInstance().getSpectators().get(player);
        if (spectatable == null) return;

        if (spectatable instanceof Match match) {
            buildSpectateMatchLines(player, config, sidebar, match);
        } else if (spectatable instanceof FFA ffa) {
            if (ffa.getBuildRollback() != null) {
                for (String line : config.getStringList("FFA.SPECTATE.BUILD")) {
                    sidebar.add(AdapterUtil.replaceFFASpecPlaceholders(PAPIUtil.runThroughFormat(player, line), ffa));
                }
            } else {
                for (String line : config.getStringList("FFA.SPECTATE.NON-BUILD")) {
                    sidebar.add(AdapterUtil.replaceFFASpecPlaceholders(PAPIUtil.runThroughFormat(player, line), ffa));
                }
            }
        } else if (spectatable instanceof Event event) {
            buildSpectateEventLines(player, config, sidebar, event);
        }
    }

    private void buildSpectateMatchLines(
            Player player, YamlConfiguration config, List<Component> sidebar, Match match) {
        Round round;
        String path = ladderSidebarPath(config, "SPECTATE.MATCH.LADDER.", match);
        List<String> configLines = config.getStringList(path);
        boolean useLadderSpecificConfig = config.isList(path) && !configLines.isEmpty();

        if (useLadderSpecificConfig) {
            switch (match.getType()) {
                case DUEL -> {
                    Duel duel = (Duel) match;
                    round = duel.getCurrentRound();
                    LadderType ladderType = match.getLadder().getType();

                    for (String line : config.getStringList(path)) {
                        line = AdapterUtil.replaceGhastPlaceholders(line, match, null, config);
                        switch (ladderType) {
                            case BOXING:
                                Statistic player1stats = match.getCurrentStat(duel.getPlayer1());
                                Statistic player2stats = match.getCurrentStat(duel.getPlayer2());
                                line = line.replace(
                                                "%player1hits%",
                                                String.valueOf(player1stats != null ? player1stats.getHit() : 0))
                                        .replace(
                                                "%player2hits%",
                                                String.valueOf(player2stats != null ? player2stats.getHit() : 0));
                                break;
                            case BEDWARS:
                            case FIREBALL_FIGHT:
                            case MLG_RUSH:
                                line = line.replace(
                                                "%player1BedStatus%",
                                                (Objects.requireNonNull(
                                                        round != null
                                                                        && round.getBedStatus()
                                                                                .get(duel.getTeam(duel.getPlayer1()))
                                                                ? config.getString("MATCH.BED-STATUS.NOT-DESTROYED")
                                                                : config.getString("MATCH.BED-STATUS.DESTROYED"))))
                                        .replace(
                                                "%player2BedStatus%",
                                                (Objects.requireNonNull(
                                                        round != null
                                                                        && round.getBedStatus()
                                                                                .get(duel.getTeam(duel.getPlayer2()))
                                                                ? config.getString("MATCH.BED-STATUS.NOT-DESTROYED")
                                                                : config.getString("MATCH.BED-STATUS.DESTROYED"))));
                                break;
                        }
                        sidebar.add(AdapterUtil.replaceMatchSpectatePlaceholders(
                                PAPIUtil.runThroughFormat(player, line), duel));
                    }
                }
                case PARTY_FFA -> {
                    PartyFFA partyFFA = (PartyFFA) match;
                    LadderType ladderType = match.getLadder().getType();

                    for (String line : config.getStringList(path)) {
                        line = AdapterUtil.replaceGhastPlaceholders(line, match, null, config);
                        if (ladderType == LadderType.BOXING) {
                            Player player1 = MatchUtil.getBoxingTopPlayer(partyFFA, 1);
                            if (player1 != null) {
                                line = line.replace(
                                                "%player1boxing%",
                                                ZonePractice.getMiniMessage().serialize(displayName(player1)))
                                        .replace(
                                                "%player1boxingHits%",
                                                String.valueOf(match.getCurrentStat(player1)
                                                        .getHit()));
                            } else {
                                line = line.replace("%player1boxing%", "<red>N/A")
                                        .replace("%player1boxingHits%", "<red>N/A");
                            }

                            Player player2 = MatchUtil.getBoxingTopPlayer(partyFFA, 2);
                            if (player2 != null) {
                                line = line.replace(
                                                "%player2boxing%",
                                                ZonePractice.getMiniMessage().serialize(displayName(player2)))
                                        .replace(
                                                "%player2boxingHits%",
                                                String.valueOf(match.getCurrentStat(player2)
                                                        .getHit()));
                            } else {
                                line = line.replace("%player2boxing%", "<red>N/A")
                                        .replace("%player2boxingHits%", "<red>N/A");
                            }

                            Player player3 = MatchUtil.getBoxingTopPlayer(partyFFA, 3);
                            if (player3 != null) {
                                line = line.replace(
                                                "%player3boxing%",
                                                ZonePractice.getMiniMessage().serialize(displayName(player3)))
                                        .replace(
                                                "%player3boxingHits%",
                                                String.valueOf(match.getCurrentStat(player3)
                                                        .getHit()));
                            } else {
                                line = line.replace("%player3boxing%", "<red>N/A")
                                        .replace("%player3boxingHits%", "<red>N/A");
                            }
                        }
                        sidebar.add(AdapterUtil.replaceMatchSpectatePlaceholders(
                                PAPIUtil.runThroughFormat(player, line), partyFFA));
                    }
                }
                case PARTY_SPLIT -> {
                    PartySplit partySplit = (PartySplit) match;
                    round = partySplit.getCurrentRound();
                    LadderType ladderType = match.getLadder().getType();

                    for (String line : config.getStringList(path)) {
                        line = AdapterUtil.replaceGhastPlaceholders(line, match, null, config);
                        switch (ladderType) {
                            case BOXING:
                                line = line.replace(
                                                "%team1boxingHits%",
                                                String.valueOf(Boxing.getTeamBoxingStrokes(
                                                        match, partySplit.getTeamPlayers(TeamEnum.TEAM1))))
                                        .replace(
                                                "%team2boxingHits%",
                                                String.valueOf(Boxing.getTeamBoxingStrokes(
                                                        match, partySplit.getTeamPlayers(TeamEnum.TEAM2))));
                                break;
                            case BEDWARS:
                            case FIREBALL_FIGHT:
                            case MLG_RUSH:
                                line = line.replace(
                                                "%team1BedStatus%",
                                                (Objects.requireNonNull(
                                                        round != null
                                                                        && round.getBedStatus()
                                                                                .get(TeamEnum.TEAM1)
                                                                ? config.getString("MATCH.BED-STATUS.NOT-DESTROYED")
                                                                : config.getString("MATCH.BED-STATUS.DESTROYED"))))
                                        .replace(
                                                "%team2BedStatus%",
                                                (Objects.requireNonNull(
                                                        round != null
                                                                        && round.getBedStatus()
                                                                                .get(TeamEnum.TEAM2)
                                                                ? config.getString("MATCH.BED-STATUS.NOT-DESTROYED")
                                                                : config.getString("MATCH.BED-STATUS.DESTROYED"))));
                                break;
                        }
                        sidebar.add(AdapterUtil.replaceMatchSpectatePlaceholders(
                                PAPIUtil.runThroughFormat(player, line), partySplit));
                    }
                }
                case PARTY_VS_PARTY -> {
                    PartyVsParty partyVsParty = (PartyVsParty) match;
                    round = partyVsParty.getCurrentRound();
                    LadderType ladderType = match.getLadder().getType();

                    for (String line : config.getStringList(path)) {
                        line = AdapterUtil.replaceGhastPlaceholders(line, match, null, config);
                        switch (ladderType) {
                            case BOXING:
                                line = line.replace(
                                                "%team1boxingHits%",
                                                String.valueOf(Boxing.getTeamBoxingStrokes(
                                                        match, partyVsParty.getTeamPlayers(TeamEnum.TEAM1))))
                                        .replace(
                                                "%team2boxingHits%",
                                                String.valueOf(Boxing.getTeamBoxingStrokes(
                                                        match, partyVsParty.getTeamPlayers(TeamEnum.TEAM2))));
                                break;
                            case BEDWARS:
                            case FIREBALL_FIGHT:
                            case MLG_RUSH:
                                line = line.replace(
                                                "%team1BedStatus%",
                                                (Objects.requireNonNull(
                                                        round.getBedStatus().get(TeamEnum.TEAM1)
                                                                ? config.getString("MATCH.BED-STATUS.NOT-DESTROYED")
                                                                : config.getString("MATCH.BED-STATUS.DESTROYED"))))
                                        .replace(
                                                "%team2BedStatus%",
                                                (Objects.requireNonNull(
                                                        round.getBedStatus().get(TeamEnum.TEAM2)
                                                                ? config.getString("MATCH.BED-STATUS.NOT-DESTROYED")
                                                                : config.getString("MATCH.BED-STATUS.DESTROYED"))));
                                break;
                        }
                        sidebar.add(AdapterUtil.replaceMatchSpectatePlaceholders(
                                PAPIUtil.runThroughFormat(player, line), partyVsParty));
                    }
                }
                case BOT -> {
                    for (String line : configLines) {
                        line = AdapterUtil.replaceGhastPlaceholders(line, match, null, config);
                        sidebar.add(AdapterUtil.replaceMatchSpectatePlaceholders(
                                PAPIUtil.runThroughFormat(player, line), match));
                    }
                }
            }
        } else {
            for (String line :
                    config.getStringList("SPECTATE.MATCH." + match.getType().name())) {
                sidebar.add(
                        AdapterUtil.replaceMatchSpectatePlaceholders(PAPIUtil.runThroughFormat(player, line), match));
            }
        }
    }

    private void buildSpectateEventLines(
            Player player, YamlConfiguration config, List<Component> sidebar, Event event) {
        String path = "SPECTATE.EVENT." + event.getType().name().toUpperCase();
        switch (event.getType()) {
            case LMS -> {
                LMS lms = (LMS) event;
                for (String line : config.getStringList(path)) {
                    line = line.replace("%players%", String.valueOf(lms.getStartPlayerCount()))
                            .replace(
                                    "%alivePlayers%",
                                    String.valueOf(lms.getPlayers().size()))
                            .replace("%duration%", lms.getDurationRunnable().getFormattedTime());
                    sidebar.add(PAPIUtil.runThroughFormat(player, line));
                }
            }
            case OITC -> {
                OITC oitc = (OITC) event;
                Player highestPointPlayer = oitc.getHighestPointPlayer();
                String topPlayerName = highestPointPlayer != null
                        ? ZonePractice.getMiniMessage().serialize(displayName(highestPointPlayer))
                        : "<red>N/A";
                String topPlayerScore = highestPointPlayer != null
                        ? String.valueOf(oitc.getPlayerPoints().get(highestPointPlayer))
                        : "0";

                for (String line : config.getStringList(path)) {
                    line = line.replace("%topPlayer%", topPlayerName)
                            .replace("%topScore%", topPlayerScore)
                            .replace(
                                    "%players%",
                                    String.valueOf(oitc.getPlayerPoints().size()))
                            .replace(
                                    "%alivePlayers%",
                                    String.valueOf(oitc.getPlayers().size()))
                            .replace("%duration%", oitc.getDurationRunnable().getFormattedTime());
                    sidebar.add(PAPIUtil.runThroughFormat(player, line));
                }
            }
            case TNTTAG -> {
                TNTTag tntTag = (TNTTag) event;
                for (String line : config.getStringList(path)) {
                    line = line.replace(
                                    "%explosionTime%",
                                    (tntTag.getDurationRunnable() != null
                                            ? String.valueOf(
                                                    tntTag.getDurationRunnable().getSeconds())
                                            : "0"))
                            .replace(
                                    "%alivePlayers%",
                                    String.valueOf(tntTag.getPlayers().size()));
                    sidebar.add(PAPIUtil.runThroughFormat(player, line));
                }
            }
            case BRACKETS, SUMO -> {
                DuelEvent duelEvent = (DuelEvent) event;
                for (String line : config.getStringList(path)) {
                    line = line.replace("%players%", String.valueOf(duelEvent.getStartPlayerCount()))
                            .replace(
                                    "%alivePlayers%",
                                    String.valueOf(duelEvent.getPlayers().size()))
                            .replace(
                                    "%timeLeft%",
                                    (duelEvent.getDurationRunnable() != null
                                            ? duelEvent.getDurationRunnable().getFormattedTime()
                                            : "0"))
                            .replace("%round%", String.valueOf(duelEvent.getRound()));
                    sidebar.add(PAPIUtil.runThroughFormat(player, line));
                }
            }
            case SPLEGG -> {
                Splegg splegg = (Splegg) event;
                for (String line : config.getStringList(path)) {
                    line = line.replace("%players%", String.valueOf(splegg.getStartPlayerCount()))
                            .replace(
                                    "%alivePlayers%",
                                    String.valueOf(splegg.getPlayers().size()))
                            .replace(
                                    "%timeLeft%",
                                    (splegg.getDurationRunnable() != null
                                            ? splegg.getDurationRunnable().getFormattedTime()
                                            : "0"));
                    sidebar.add(PAPIUtil.runThroughFormat(player, line));
                }
            }
            case JUGGERNAUT -> {
                Juggernaut juggernaut = (Juggernaut) event;
                for (String line : config.getStringList(path)) {
                    line = line.replace("%players%", String.valueOf(juggernaut.getStartPlayerCount()))
                            .replace(
                                    "%alivePlayers%",
                                    String.valueOf(juggernaut.getPlayers().size() - 1))
                            .replace(
                                    "%duration%",
                                    juggernaut.getDurationRunnable().getFormattedTime());
                    sidebar.add(PAPIUtil.runThroughFormat(player, line));
                }
            }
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
