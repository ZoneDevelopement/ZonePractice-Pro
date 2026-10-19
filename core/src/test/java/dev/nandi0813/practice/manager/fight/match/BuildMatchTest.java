package dev.nandi0813.practice.manager.fight.match;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.nandi0813.practice.manager.arena.ArenaManager;
import dev.nandi0813.practice.manager.arena.arenas.Arena;
import dev.nandi0813.practice.manager.arena.arenas.ArenaCopy;
import dev.nandi0813.practice.manager.arena.arenas.interfaces.NormalArena;
import dev.nandi0813.practice.manager.fight.match.enums.MatchStatus;
import dev.nandi0813.practice.manager.ladder.abstraction.normal.NormalLadder;
import dev.nandi0813.practice.manager.ladder.enums.LadderType;
import dev.nandi0813.practice.manager.ladder.enums.WeightClassType;
import dev.nandi0813.practice.manager.queue.QueueManager;
import dev.nandi0813.practice.testkit.Blocks;
import dev.nandi0813.practice.testkit.Fixtures;
import dev.nandi0813.practice.testkit.PluginTestBase;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

final class BuildMatchTest extends PluginTestBase {

    static NormalLadder build;
    static Arena arena;
    static NormalLadder breakAll;
    static Arena breakAllArena;
    static NormalLadder basic;
    static Arena basicArena;

    @BeforeAll
    static void setUpLaddersAndArenas() {
        build = Fixtures.ladder("BBuild", LadderType.BUILD, WeightClassType.UNRANKED);
        arena = Fixtures.buildArena("BArena", build);
        breakAll = Fixtures.ladder("BBreakAll", LadderType.BUILD, WeightClassType.UNRANKED);
        breakAll.setBreakAllBlocks(true);
        breakAllArena = Fixtures.buildArena("BAllArena", breakAll);
        basic = Fixtures.ladder("BBasic", LadderType.BASIC, WeightClassType.UNRANKED);
        basicArena = Fixtures.arena("BBasicArena", basic);
    }

    private static Match startMatch(NormalLadder ladder, PlayerMock a, PlayerMock b) {
        QueueManager.getInstance().createUnrankedQueue(a, ladder);
        QueueManager.getInstance().createUnrankedQueue(b, ladder);
        tickUntil(
                () -> MatchManager.getInstance().getPlayerMatches().containsKey(a)
                        && MatchManager.getInstance().getPlayerMatches().containsKey(b),
                200,
                "match start");
        Match m = MatchManager.getInstance().getPlayerMatches().get(a);
        tickUntil(() -> m.getStatus() == MatchStatus.LIVE, 300, "match live");
        return m;
    }

    private static void endMatch(Match m, PlayerMock loser, PlayerMock winner) {
        loser.damage(1000, winner);
        tickUntil(() -> !MatchManager.getInstance().getLiveMatches().contains(m), 600, "match end");
        tickUntil(() -> m.getArena().isAvailable(), 600, "arena available after rollback");
    }

    // Each test uses its own block: MockBukkit keeps a stale BlockState after a block is rolled back.
    private static Location at(NormalArena origin, int dx, int dy, int dz) {
        return origin.getPosition1().clone().add(dx, dy, dz);
    }

    @Test
    void placedBlockIsRolledBackAfterTheMatch() {
        PlayerMock a = join("BuildA1");
        PlayerMock b = join("BuildB1");
        Match m = startMatch(build, a, b);
        BlockPlaceEvent event = Blocks.place(a, Material.STONE, at(arena, 2, 1, 3));
        assertFalse(event.isCancelled(), "placement inside the arena allowed");
        assertEquals(Material.STONE, at(arena, 2, 1, 3).getBlock().getType(), "block placed");
        endMatch(m, b, a);
        assertEquals(Material.AIR, at(arena, 2, 1, 3).getBlock().getType(), "placed block rolled back");
        quit(a);
        quit(b);
    }

    @Test
    void placingOutsideTheArenaIsCancelled() {
        PlayerMock a = join("BuildA2");
        PlayerMock b = join("BuildB2");
        Match m = startMatch(build, a, b);
        BlockPlaceEvent event = Blocks.place(a, Material.STONE, at(arena, 40, 0, 0));
        assertTrue(event.isCancelled(), "placement outside the cuboid cancelled");
        assertEquals(Material.AIR, at(arena, 40, 0, 0).getBlock().getType(), "no block left outside");
        endMatch(m, b, a);
        quit(a);
        quit(b);
    }

    @Test
    void naturalArenaBlockCannotBeBroken() {
        Location natural = at(arena, 3, -1, 3);
        natural.getBlock().setType(Material.STONE);
        PlayerMock a = join("BuildA3");
        PlayerMock b = join("BuildB3");
        Match m = startMatch(build, a, b);
        BlockBreakEvent event = Blocks.breakBlock(a, natural.getBlock());
        assertTrue(event.isCancelled(), "natural block break cancelled");
        assertEquals(Material.STONE, natural.getBlock().getType(), "natural block kept during the match");
        endMatch(m, b, a);
        assertEquals(Material.STONE, natural.getBlock().getType(), "natural block kept after the match");
        natural.getBlock().setType(Material.AIR);
        quit(a);
        quit(b);
    }

    @Test
    void placedBlockCanBeBroken() {
        PlayerMock a = join("BuildA4");
        PlayerMock b = join("BuildB4");
        Match m = startMatch(build, a, b);
        Blocks.place(a, Material.STONE, at(arena, 5, 1, 3));
        BlockBreakEvent event = Blocks.breakBlock(a, at(arena, 5, 1, 3).getBlock());
        assertFalse(event.isCancelled(), "placed block break allowed");
        assertEquals(Material.AIR, at(arena, 5, 1, 3).getBlock().getType(), "placed block removed");
        endMatch(m, b, a);
        assertEquals(Material.AIR, at(arena, 5, 1, 3).getBlock().getType(), "still air after the match");
        quit(a);
        quit(b);
    }

    @Test
    void breakAllBlocksRestoresNaturalBlocks() {
        Location natural = at(breakAllArena, 3, -1, 3);
        natural.getBlock().setType(Material.STONE);
        PlayerMock a = join("BuildA5");
        PlayerMock b = join("BuildB5");
        Match m = startMatch(breakAll, a, b);
        BlockBreakEvent event = Blocks.breakBlock(a, natural.getBlock());
        assertFalse(event.isCancelled(), "natural block break allowed with break-all-blocks");
        assertEquals(Material.AIR, natural.getBlock().getType(), "natural block removed");
        endMatch(m, b, a);
        assertEquals(Material.STONE, natural.getBlock().getType(), "natural block restored after the match");
        natural.getBlock().setType(Material.AIR);
        quit(a);
        quit(b);
    }

    @Test
    void buildLimitCancelsPlacementAtTheLimit() {
        arena.setBuildMax(true);
        arena.setBuildMaxValue(arena.getPosition1().getBlockY() + 3);
        try {
            PlayerMock a = join("BuildA6");
            PlayerMock b = join("BuildB6");
            Match m = startMatch(build, a, b);
            assertTrue(Blocks.place(a, Material.STONE, at(arena, 2, 3, 3)).isCancelled(), "at the limit cancelled");
            assertFalse(Blocks.place(a, Material.STONE, at(arena, 2, 2, 3)).isCancelled(), "below the limit allowed");
            endMatch(m, b, a);
            quit(a);
            quit(b);
        } finally {
            arena.setBuildMax(false);
        }
    }

    @Test
    void nonBuildLadderCannotPlace() {
        PlayerMock a = join("BuildA7");
        PlayerMock b = join("BuildB7");
        Match m = startMatch(basic, a, b);
        BlockPlaceEvent event = Blocks.place(a, Material.STONE, at(basicArena, 2, 1, 3));
        assertTrue(event.isCancelled(), "placement on a non-build ladder cancelled");
        assertEquals(Material.AIR, at(basicArena, 2, 1, 3).getBlock().getType(), "no block placed");
        endMatch(m, b, a);
        quit(a);
        quit(b);
    }

    @Test
    void arenaCopyIsUsedWhenTheMainArenaIsBusy() {
        ArenaCopy copy = new ArenaCopy("BArena_1", arena);
        copy.setCorner1(arena.getCorner1().clone().add(0, 0, 50));
        copy.setCorner2(arena.getCorner2().clone().add(0, 0, 50));
        copy.createCuboid();
        copy.setPosition1(arena.getPosition1().clone().add(0, 0, 50));
        copy.setPosition2(arena.getPosition2().clone().add(0, 0, 50));
        arena.getCopies().add(copy);
        try {
            PlayerMock a = join("BuildA8");
            PlayerMock b = join("BuildB8");
            PlayerMock c = join("BuildC8");
            PlayerMock d = join("BuildD8");
            Match first = startMatch(build, a, b);
            Match second = startMatch(build, c, d);
            assertNotSame(first.getArena(), second.getArena(), "second match uses another arena");
            assertSame(copy, second.getArena(), "second match uses the copy");

            Location copyBlock = at(copy, 2, 1, 3);
            assertFalse(Blocks.place(c, Material.STONE, copyBlock).isCancelled(), "placement in the copy allowed");
            assertEquals(Material.STONE, copyBlock.getBlock().getType(), "block placed in the copy");

            endMatch(first, b, a);
            endMatch(second, d, c);
            assertTrue(arena.isAvailable(), "main arena available");
            assertTrue(copy.isAvailable(), "copy available");
            assertEquals(Material.AIR, copyBlock.getBlock().getType(), "copy block rolled back");
            quit(a);
            quit(b);
            quit(c);
            quit(d);
        } finally {
            arena.getCopies().remove(copy);
            ArenaManager.getInstance().getArenaCuboids().remove(copy.getCuboid());
        }
    }
}
