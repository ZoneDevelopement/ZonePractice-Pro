package dev.nandi0813.practice.command;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.nandi0813.practice.manager.fight.match.Match;
import dev.nandi0813.practice.manager.fight.match.MatchManager;
import dev.nandi0813.practice.manager.fight.match.type.duel.Duel;
import dev.nandi0813.practice.manager.ladder.LadderManager;
import dev.nandi0813.practice.manager.ladder.abstraction.normal.NormalLadder;
import dev.nandi0813.practice.manager.ladder.enums.LadderType;
import dev.nandi0813.practice.manager.ladder.enums.WeightClassType;
import dev.nandi0813.practice.manager.profile.Profile;
import dev.nandi0813.practice.manager.profile.ProfileManager;
import dev.nandi0813.practice.testkit.Fixtures;
import dev.nandi0813.practice.testkit.PluginTestBase;
import java.util.ArrayList;
import java.util.List;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.command.MessageTarget;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

/** Arguments that players and the console share, where the two must differ. */
final class PlayerAndConsoleArgsTest extends PluginTestBase {

    static NormalLadder ladder;
    static PlayerMock op;
    static PlayerMock target;
    static PlayerMock targetOp;
    static Profile offline;

    @BeforeAll
    static void setUpPlayers() {
        ladder = Fixtures.ladder("PcLadder", LadderType.BASIC, WeightClassType.UNRANKED_AND_RANKED);
        op = join("PcOp");
        target = join("PcTarget");
        targetOp = join("PcTargetOp");
        op.setOp(true);
        targetOp.setOp(true);
        PlayerMock leaver = join("PcOffline");
        offline = profile(leaver);
        quit(leaver);
    }

    private static Profile profile(PlayerMock player) {
        return ProfileManager.getInstance().getProfile(player);
    }

    private static String asPlayer(String command) {
        messages(op);
        op.performCommand(command);
        return String.join("\n", messages(op));
    }

    private static String asConsole(String command) {
        consoleMessages();
        server.dispatchCommand(server.getConsoleSender(), command);
        return String.join("\n", consoleMessages());
    }

    private static List<String> consoleMessages() {
        List<String> lines = new ArrayList<>();
        Component line;
        while ((line = ((MessageTarget) server.getConsoleSender()).nextComponentMessage()) != null)
            lines.add(PlainTextComponentSerializer.plainText().serialize(line));
        return lines;
    }

    @Test
    void onlyPlayersAreStoppedByOpTargets() {
        for (String limit : List.of("ranked", "unranked")) {
            assertTrue(asPlayer("practice " + limit + " add PcTargetOp 2").contains("You can't change"));
            assertTrue(asConsole("practice " + limit + " add PcTargetOp 2").contains("extra " + limit));
        }
        assertTrue(asPlayer("practice exp set PcTargetOp 70").contains("You can't change"));
        assertTrue(asConsole("practice exp set PcTargetOp 70").contains("70"));
        assertEquals(70, profile(targetOp).getStats().getExperience());
    }

    @Test
    void rankedAndUnrankedLimitsAreSeparate() {
        Profile profile = profile(target);
        profile.setRankedLeft(3);
        profile.setUnrankedLeft(4);
        asPlayer("practice ranked add PcTarget 2");
        assertEquals(List.of(5, 4), List.of(profile.getRankedLeft(), profile.getUnrankedLeft()));
        asConsole("practice unranked add PcTarget 3");
        assertEquals(List.of(5, 7), List.of(profile.getRankedLeft(), profile.getUnrankedLeft()));
    }

    @Test
    void onlyTheConsoleChangesEloOfOfflinePlayers() {
        int elo = offline.getStats().getLadderStat(ladder).getElo();
        assertEquals("PcOffline is not online.", asPlayer("practice elo set PcOffline PcLadder 1500"));
        assertEquals(elo, offline.getStats().getLadderStat(ladder).getElo());
        asConsole("practice elo set PcOffline PcLadder 1500");
        assertEquals(1500, offline.getStats().getLadderStat(ladder).getElo());
        asConsole("practice elo reset PcOffline *");
        assertEquals(
                LadderManager.getDEFAULT_ELO(),
                offline.getStats().getLadderStat(ladder).getElo());
    }

    @Test
    void rankedBansAreForPlayersOnly() {
        assertTrue(asConsole("practice ranked ban PcTarget too good").contains("/practice ranked reset"));
        assertFalse(profile(target).getRankedBan().isBanned());
        assertTrue(asPlayer("practice ranked ban PcTarget too good").contains("too good"));
        assertTrue(profile(target).getRankedBan().isBanned());
        asPlayer("practice ranked unban PcTarget");
        assertFalse(profile(target).getRankedBan().isBanned());
    }

    @Test
    void nametagMessagesNameTheSender() {
        messages(target);
        asConsole("practice nametag prefix PcTarget Big Boss");
        assertEquals(List.of("Console set your prefix to Big Boss."), messages(target));
        asPlayer("practice nametag SUFFIX PcTarget End");
        assertEquals(List.of("PcOp set your suffix to End."), messages(target));
    }

    @Test
    void limitMessagesNameTheTarget() {
        for (String limit : List.of("ranked", "unranked")) {
            assertTrue(asPlayer("practice " + limit + " add PcNobody 2").contains("PcNobody"), limit);
            assertFalse(asPlayer("practice " + limit + " add PcTargetOp 2").contains("%"), limit);
            assertFalse(asConsole("practice " + limit + " reset PcNobody").contains("%"), limit);
        }
        assertEquals(List.of("PcTarget", "PcTargetOp"), complete("practice", "unranked", "add", "pct"));
    }

    @Test
    void wrongMatchStatsArgumentsGiveAMessage() {
        Match match = new Duel(ladder, Fixtures.arena("PcArena", ladder), List.of(target, targetOp), false, 1);
        MatchManager.getInstance().getMatches().put("PcMatch", match);
        assertTrue(asPlayer("matchinv PcMatch notAUuid 1").contains("statistics are not available"));
        MatchManager.getInstance().getMatches().remove("PcMatch");
    }

    @Test
    void tabCompletionKeepsItsFilters() {
        NormalLadder disabled = Fixtures.ladder("PcDisabled", LadderType.BASIC, WeightClassType.UNRANKED);
        disabled.setEnabled(false);
        assertEquals(List.of("PcDisabled"), complete("ladder", "delete", "pc"));
        assertEquals(List.of("PcLadder"), complete("ladder", "freeze", "pc"));
        assertEquals(List.of("PcDisabled", "PcLadder"), complete("ladder", "info", "pc"));
        assertEquals(List.of(), complete("ladder", "info", "pc", ""));
        assertEquals(List.of("PcTarget", "PcTargetOp"), complete("practice", "elo", "set", "pct"));
    }

    private static List<String> complete(String command, String... args) {
        return plugin.getCommand(command).tabComplete(op, command, args);
    }
}
