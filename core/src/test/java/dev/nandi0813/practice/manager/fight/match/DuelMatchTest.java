package dev.nandi0813.practice.manager.fight.match;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.nandi0813.api.Event.Match.MatchStartEvent;
import dev.nandi0813.practice.manager.arena.arenas.Arena;
import dev.nandi0813.practice.manager.backend.LanguageManager;
import dev.nandi0813.practice.manager.fight.match.enums.MatchStatus;
import dev.nandi0813.practice.manager.fight.match.enums.RoundStatus;
import dev.nandi0813.practice.manager.fight.match.type.duel.Duel;
import dev.nandi0813.practice.manager.fight.match.util.MatchFightPlayer;
import dev.nandi0813.practice.manager.fight.match.util.MatchPreparation;
import dev.nandi0813.practice.manager.ladder.abstraction.normal.NormalLadder;
import dev.nandi0813.practice.manager.ladder.enums.LadderType;
import dev.nandi0813.practice.manager.ladder.enums.WeightClassType;
import dev.nandi0813.practice.manager.profile.ProfileManager;
import dev.nandi0813.practice.manager.profile.enums.ProfileStatus;
import dev.nandi0813.practice.manager.queue.QueueManager;
import dev.nandi0813.practice.manager.spectator.SpectatorManager;
import dev.nandi0813.practice.testkit.Fixtures;
import dev.nandi0813.practice.testkit.PluginTestBase;
import dev.nandi0813.practice.testkit.TestWorld;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;
import java.util.stream.Stream;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.HandlerList;
import org.bukkit.event.Listener;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

final class DuelMatchTest extends PluginTestBase {

    static NormalLadder ladder;
    static Arena arena;

    @BeforeAll
    static void setUpLadderAndArena() {
        ladder = Fixtures.ladder("DSword", LadderType.BASIC, WeightClassType.UNRANKED);
        arena = Fixtures.arena("DArena", ladder);
    }

    private static Match startDuel(PlayerMock a, PlayerMock b) {
        QueueManager.getInstance().createUnrankedQueue(a, ladder);
        QueueManager.getInstance().createUnrankedQueue(b, ladder);
        tickUntil(
                () -> MatchManager.getInstance().getPlayerMatches().containsKey(a)
                        && MatchManager.getInstance().getPlayerMatches().containsKey(b),
                200,
                "match start");
        return MatchManager.getInstance().getPlayerMatches().get(a);
    }

    @Test
    void matchStartsInTheArenaAndGoesLive() {
        PlayerMock a = join("DuelA1");
        PlayerMock b = join("DuelB1");
        Match m = startDuel(a, b);
        assertTrue(arena.getCuboid().contains(a.getLocation()), "teleported into arena");
        tickUntil(() -> m.getStatus() == MatchStatus.LIVE, 300, "match live");
        assertTrue(
                Arrays.stream(a.getInventory().getContents())
                        .anyMatch(i -> i != null && i.getType() == Material.DIAMOND_SWORD),
                "kit given");
        b.damage(1000, a);
        tickUntil(() -> !MatchManager.getInstance().getLiveMatches().contains(m), 400, "match end");
        quit(a);
        quit(b);
    }

    @Test
    void enderChestLadderGivesEachPlayerOwnChest() {
        NormalLadder enderLadder = Fixtures.ladder("DEnder", LadderType.BASIC, WeightClassType.UNRANKED);
        Fixtures.arena("DEnderArena", enderLadder);
        ItemStack[] enderChest = new ItemStack[27];
        enderChest[3] = new ItemStack(Material.DIAMOND, 2);
        enderLadder.getKitData().setEnderChest(enderChest);

        PlayerMock a = join("DuelE1");
        PlayerMock b = join("DuelE2");
        QueueManager.getInstance().createUnrankedQueue(a, enderLadder);
        QueueManager.getInstance().createUnrankedQueue(b, enderLadder);
        tickUntil(
                () -> MatchManager.getInstance().getPlayerMatches().containsKey(a)
                        && MatchManager.getInstance().getPlayerMatches().containsKey(b),
                200,
                "match start");
        Match m = MatchManager.getInstance().getPlayerMatches().get(a);
        tickUntil(() -> m.getStatus() == MatchStatus.LIVE, 300, "match live");

        MatchFightPlayer fightA = m.getMatchPlayers().get(a);
        MatchFightPlayer fightB = m.getMatchPlayers().get(b);
        assertNotNull(fightA.getEnderChest());
        assertEquals(27, fightA.getEnderChest().getSize());
        assertEquals(Material.DIAMOND, fightA.getEnderChest().getItem(3).getType());
        assertNotNull(fightB.getEnderChest());
        assertNotSame(fightA.getEnderChest(), fightB.getEnderChest());

        b.damage(1000, a);
        tickUntil(() -> !MatchManager.getInstance().getLiveMatches().contains(m), 400, "match end");
        quit(a);
        quit(b);
    }

    @Test
    void killEndsTheMatchAndRecordsStats() {
        PlayerMock a = join("DuelA2");
        PlayerMock b = join("DuelB2");
        Match m = startDuel(a, b);
        tickUntil(() -> m.getStatus() == MatchStatus.LIVE, 300, "match live");
        b.damage(1000, a);
        tickUntil(() -> !MatchManager.getInstance().getLiveMatches().contains(m), 400, "match end");
        assertEquals(
                ProfileStatus.LOBBY, ProfileManager.getInstance().getProfile(a).getStatus());
        assertEquals(
                ProfileStatus.LOBBY, ProfileManager.getInstance().getProfile(b).getStatus());
        assertEquals(
                1,
                ProfileManager.getInstance()
                        .getProfile(a)
                        .getStats()
                        .getLadderStat(ladder)
                        .getUnRankedWins());
        assertEquals(
                1,
                ProfileManager.getInstance()
                        .getProfile(b)
                        .getStats()
                        .getLadderStat(ladder)
                        .getUnRankedLosses());
        assertFalse(MatchManager.getInstance().getPlayerMatches().containsKey(a));
        assertFalse(MatchManager.getInstance().getPlayerMatches().containsKey(b));
        assertFalse(MatchManager.getInstance().getLiveMatches().contains(m));
        quit(a);
        quit(b);
    }

    @Test
    void quitMidMatchGivesTheOpponentTheWin() {
        PlayerMock a = join("DuelA3");
        PlayerMock b = join("DuelB3");
        Match m = startDuel(a, b);
        tickUntil(() -> m.getStatus() == MatchStatus.LIVE, 300, "match live");
        quit(b);
        tickUntil(() -> !MatchManager.getInstance().getLiveMatches().contains(m), 400, "match end");
        assertEquals(
                ProfileStatus.LOBBY, ProfileManager.getInstance().getProfile(a).getStatus());
        assertEquals(
                1,
                ProfileManager.getInstance()
                        .getProfile(a)
                        .getStats()
                        .getLadderStat(ladder)
                        .getUnRankedWins());
        assertFalse(MatchManager.getInstance().getPlayerMatches().containsKey(a));
        assertFalse(MatchManager.getInstance().getPlayerMatches().containsKey(b));
        quit(a);
    }

    @Test
    void roundEndMessageResolvesDuelPlaceholders() {
        Object originalLine = LanguageManager.getConfig().get("MATCH.DUEL.MATCH-END-ROUND");
        int originalRounds = ladder.getRounds();
        LanguageManager.getConfig()
                .set(
                        "MATCH.DUEL.MATCH-END-ROUND",
                        List.of("RoundEnd [%your_player_head%][%enemy_player_head%] %roundsNumber%-%enemyRoundsNumber%"
                                + " %enemyNameOnly% %roundDuration% %playerTeamColor%%rounds% %enemyRounds%"));
        ladder.setRounds(2);
        try {
            PlayerMock a = join("DuelA9");
            PlayerMock b = join("DuelB9");
            PlayerMock c = join("DuelC9");
            Match m = startDuel(a, b);
            tickUntil(() -> m.getStatus() == MatchStatus.LIVE, 300, "match live");
            m.addSpectator(c, null, false, false);
            messages(a);
            messages(b);
            messages(c);

            List<String> aLines = new ArrayList<>();
            List<String> bLines = new ArrayList<>();
            List<String> cLines = new ArrayList<>();
            b.damage(1000, a);
            tickUntil(
                    () -> {
                        aLines.addAll(messages(a));
                        bLines.addAll(messages(b));
                        cLines.addAll(messages(c));
                        return Stream.of(aLines, bLines, cLines)
                                .allMatch(lines -> lines.stream().anyMatch(l -> l.contains("RoundEnd")));
                    },
                    300,
                    "round end message");
            String aLine = roundEndLine(aLines);
            String bLine = roundEndLine(bLines);
            assertFalse(aLine.contains("%"), "every duel placeholder resolved: " + aLine);
            assertFalse(bLine.contains("%"), "every duel placeholder resolved: " + bLine);
            assertTrue(aLine.contains(" 1-0 DuelB9 "), "winner sees both scores and the enemy name: " + aLine);
            assertTrue(bLine.contains(" 0-1 DuelA9 "), "loser sees both scores and the enemy name: " + bLine);
            Player player1 = ((Duel) m).getPlayer1();
            assertEquals(player1 == a ? aLine : bLine, roundEndLine(cLines), "spectator sees player 1's view");

            tickUntil(() -> m.getCurrentRound().getRoundStatus() == RoundStatus.LIVE, 600, "second round live");
            b.damage(1000, a);
            tickUntil(() -> !MatchManager.getInstance().getLiveMatches().contains(m), 600, "match end");
            quit(a);
            quit(b);
            quit(c);
        } finally {
            LanguageManager.getConfig().set("MATCH.DUEL.MATCH-END-ROUND", originalLine);
            ladder.setRounds(originalRounds);
        }
    }

    @Test
    void roundInventoriesAvailableAfterEachRound() {
        int originalRounds = ladder.getRounds();
        ladder.setRounds(2);
        try {
            PlayerMock a = join("DuelA10");
            PlayerMock b = join("DuelB10");
            Match m = startDuel(a, b);
            tickUntil(() -> m.getStatus() == MatchStatus.LIVE, 300, "match live");
            matchinvCommands(a);
            matchinvCommands(b);

            UUID aUuid = ProfileManager.getInstance().getUuids().get(a);
            UUID bUuid = ProfileManager.getInstance().getUuids().get(b);
            List<String> aCommands = new ArrayList<>();
            List<String> bCommands = new ArrayList<>();
            b.damage(1000, a);
            tickUntil(
                    () -> {
                        aCommands.addAll(matchinvCommands(a));
                        bCommands.addAll(matchinvCommands(b));
                        return aCommands.contains("/matchinv " + m.getId() + " " + aUuid + " 1")
                                && bCommands.contains("/matchinv " + m.getId() + " " + bUuid + " 1");
                    },
                    300,
                    "round 1 inventory links");
            assertTrue(MatchManager.getInstance().getLiveMatches().contains(m), "match continues after round 1");
            assertTrue(m.getMatchStatsGuis().get(aUuid).getGui().containsKey(1), "round 1 inventory for player A");
            assertTrue(m.getMatchStatsGuis().get(bUuid).getGui().containsKey(1), "round 1 inventory for player B");

            tickUntil(() -> m.getCurrentRound().getRoundStatus() == RoundStatus.LIVE, 600, "second round live");
            b.damage(1000, a);
            tickUntil(() -> !MatchManager.getInstance().getLiveMatches().contains(m), 600, "match end");
            quit(a);
            quit(b);
        } finally {
            ladder.setRounds(originalRounds);
        }
    }

    private static List<String> matchinvCommands(PlayerMock player) {
        List<String> commands = new ArrayList<>();
        Component message;
        while ((message = player.nextComponentMessage()) != null) collectCommands(message, commands);
        return commands;
    }

    private static void collectCommands(Component component, List<String> commands) {
        ClickEvent click = component.clickEvent();
        if (click != null && click.action() == ClickEvent.Action.RUN_COMMAND) commands.add(click.value());
        component.children().forEach(child -> collectCommands(child, commands));
    }

    private static String roundEndLine(List<String> lines) {
        return lines.stream().filter(l -> l.contains("RoundEnd")).findFirst().orElseThrow();
    }

    private static TestWorld holdArenaChunks() {
        TestWorld world = (TestWorld) arena.getCuboid().getWorld();
        world.unloadChunk(
                arena.getPosition1().getBlockX() >> 4, arena.getPosition1().getBlockZ() >> 4, false);
        world.setDeferAsyncLoads(true);
        return world;
    }

    @Test
    void matchWaitsForItsArenaChunks() {
        TestWorld world = holdArenaChunks();
        try {
            PlayerMock a = join("DuelA4");
            PlayerMock b = join("DuelB4");
            QueueManager.getInstance().createUnrankedQueue(a, ladder);
            QueueManager.getInstance().createUnrankedQueue(b, ladder);
            tickUntil(() -> MatchPreparation.waiting() == 1, 200, "match waits for arena chunks");
            assertFalse(MatchManager.getInstance().getPlayerMatches().containsKey(a), "match not started yet");
            assertFalse(arena.getCuboid().contains(a.getLocation()), "not teleported before chunks load");

            world.completeAsyncLoads();
            tickUntil(() -> MatchManager.getInstance().getPlayerMatches().containsKey(a), 200, "match start");
            Match m = MatchManager.getInstance().getPlayerMatches().get(a);
            assertTrue(arena.getCuboid().contains(a.getLocation()), "teleported into arena");
            tickUntil(() -> m.getStatus() == MatchStatus.LIVE, 300, "match live");
            b.damage(1000, a);
            tickUntil(() -> !MatchManager.getInstance().getLiveMatches().contains(m), 400, "match end");
            quit(a);
            quit(b);
        } finally {
            world.setDeferAsyncLoads(false);
            world.completeAsyncLoads();
        }
    }

    @Test
    void arenaThatNeverLoadsCancelsTheStart() {
        TestWorld world = holdArenaChunks();
        try {
            PlayerMock a = join("DuelA5");
            PlayerMock b = join("DuelB5");
            QueueManager.getInstance().createUnrankedQueue(a, ladder);
            QueueManager.getInstance().createUnrankedQueue(b, ladder);
            tickUntil(() -> MatchPreparation.waiting() == 1, 200, "match waits for arena chunks");
            tick(205);
            assertFalse(MatchManager.getInstance().getPlayerMatches().containsKey(a), "start cancelled for a");
            assertFalse(MatchManager.getInstance().getPlayerMatches().containsKey(b), "start cancelled for b");
            assertEquals(
                    ProfileStatus.LOBBY,
                    ProfileManager.getInstance().getProfile(a).getStatus());
            assertEquals(
                    ProfileStatus.LOBBY,
                    ProfileManager.getInstance().getProfile(b).getStatus());
            assertTrue(arena.isAvailable(), "arena is free again");
            quit(a);
            quit(b);
        } finally {
            world.setDeferAsyncLoads(false);
            world.completeAsyncLoads();
        }
    }

    @Test
    void cancelledStartLeavesNoLiveMatch() {
        AtomicBoolean fired = new AtomicBoolean();
        Listener listener = new Listener() {
            @EventHandler
            void on(MatchStartEvent e) {
                fired.set(true);
                e.setCancelled(true);
            }
        };
        Bukkit.getPluginManager().registerEvents(listener, plugin);
        PlayerMock a = join("DuelA6");
        PlayerMock b = join("DuelB6");
        try {
            QueueManager.getInstance().createUnrankedQueue(a, ladder);
            QueueManager.getInstance().createUnrankedQueue(b, ladder);
            tick(60);
            assertTrue(fired.get(), "start event fired");
            assertFalse(MatchManager.getInstance().getPlayerMatches().containsKey(a), "no match for a");
            assertFalse(MatchManager.getInstance().getPlayerMatches().containsKey(b), "no match for b");
            assertTrue(
                    MatchManager.getInstance().getLiveMatches().stream()
                            .noneMatch(m ->
                                    m.getPlayers().contains(a) || m.getPlayers().contains(b)),
                    "no live match holds either player");
            assertEquals(
                    ProfileStatus.LOBBY,
                    ProfileManager.getInstance().getProfile(a).getStatus());
            assertEquals(
                    ProfileStatus.LOBBY,
                    ProfileManager.getInstance().getProfile(b).getStatus());
            assertDoesNotThrow(
                    () -> SpectatorManager.getInstance().getSpectatorMenuGui().update());
        } finally {
            HandlerList.unregisterAll(listener);
        }
        quit(a);
        quit(b);
    }

    @Test
    void duelMatchSizeCountsOnlyLiveUnrankedDuels() {
        PlayerMock a = join("DuelA8");
        PlayerMock b = join("DuelB8");
        Match m = startDuel(a, b);
        tickUntil(() -> m.getStatus() == MatchStatus.LIVE, 300, "match live");
        assertEquals(2, MatchManager.getInstance().getDuelMatchSize(ladder, false), "live unranked duel counted");
        assertEquals(
                0, MatchManager.getInstance().getDuelMatchSize(ladder, true), "unranked duel not counted as ranked");
        b.damage(1000, a);
        tickUntil(() -> !MatchManager.getInstance().getLiveMatches().contains(m), 400, "match end");
        assertEquals(0, MatchManager.getInstance().getDuelMatchSize(ladder, false), "ended duel not counted");
        quit(a);
        quit(b);
    }

    @Test
    void fighterWhoLeftCannotSpectateTheirMatch() {
        PlayerMock a = join("DuelA9");
        PlayerMock b = join("DuelB9");
        Match m = startDuel(a, b);
        tickUntil(() -> m.getStatus() == MatchStatus.LIVE, 300, "match live");
        quit(b);
        m.addSpectator(b, null, false, false);
        assertFalse(m.getSpectators().contains(b), "fighter who left is not added as spectator");
        quit(a);
    }

    @Test
    void spectatorMenuSkipsMatchStillStarting() {
        AtomicReference<Throwable> thrown = new AtomicReference<>();
        AtomicReference<Boolean> displayed = new AtomicReference<>();
        Listener listener = new Listener() {
            @EventHandler
            void on(MatchStartEvent e) {
                try {
                    displayed.set(((Match) e.getMatch()).canDisplay());
                } catch (Throwable t) {
                    thrown.set(t);
                }
            }
        };
        Bukkit.getPluginManager().registerEvents(listener, plugin);
        PlayerMock a = join("DuelA7");
        PlayerMock b = join("DuelB7");
        try {
            Match m = startDuel(a, b);
            tickUntil(() -> m.getStatus() == MatchStatus.LIVE, 300, "match live");
            assertNull(thrown.get(), "canDisplay threw during start");
            assertEquals(Boolean.FALSE, displayed.get(), "match still starting is not displayed");
            b.damage(1000, a);
            tickUntil(() -> !MatchManager.getInstance().getLiveMatches().contains(m), 400, "match end");
        } finally {
            HandlerList.unregisterAll(listener);
        }
        quit(a);
        quit(b);
    }
}
