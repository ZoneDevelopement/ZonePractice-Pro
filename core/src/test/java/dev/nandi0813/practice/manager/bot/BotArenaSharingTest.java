package dev.nandi0813.practice.manager.bot;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.nandi0813.api.Interface.BotFightView;
import dev.nandi0813.api.Interface.BotOpponent;
import dev.nandi0813.api.Interface.BotOptions;
import dev.nandi0813.practice.manager.arena.ArenaManager;
import dev.nandi0813.practice.manager.arena.arenas.Arena;
import dev.nandi0813.practice.manager.arena.util.ArenaWorldUtil;
import dev.nandi0813.practice.manager.fight.match.enums.MatchType;
import dev.nandi0813.practice.manager.fight.match.type.bot.BotMatch;
import dev.nandi0813.practice.manager.ladder.abstraction.normal.NormalLadder;
import dev.nandi0813.practice.manager.ladder.enums.LadderType;
import dev.nandi0813.practice.manager.ladder.enums.WeightClassType;
import dev.nandi0813.practice.testkit.Fixtures;
import dev.nandi0813.practice.testkit.PluginTestBase;
import dev.nandi0813.practice.testkit.TestWorld;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.bukkit.Chunk;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.event.world.ChunkUnloadEvent;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

// MockBukkit has no BlockMock.isPassable, so BotManager.start (which checks spawns) cannot run here.
// These tests cover the arena lease layer and the chunk and collision handling of matches built by hand.
@Tag("plugin")
class BotArenaSharingTest extends PluginTestBase {

    private static final BotOptions OPTIONS = new BotOptions("test", Map.of());

    private final List<BotMatch> matches = new ArrayList<>();
    private final List<PlayerMock> humans = new ArrayList<>();

    @AfterEach
    void tearDown() throws ReflectiveOperationException {
        activeMatches().values().removeAll(matches);
        matches.clear();
        for (PlayerMock human : humans) if (human.isOnline()) quit(human);
        humans.clear();
    }

    @Test
    void nonBuildArenaLeasesOverlapForSeveralBotMatches() {
        NormalLadder ladder = ladder("share-basic", LadderType.BASIC);
        Arena arena = Fixtures.arena("share-basic-arena", ladder);
        ArenaManager manager = ArenaManager.getInstance();
        UUID first = UUID.randomUUID();
        UUID second = UUID.randomUUID();

        assertTrue(manager.tryAcquireBotArena(arena, first));
        assertTrue(manager.tryAcquireBotArena(arena, second));
        assertEquals(2, manager.getBotLeaseCount());
        assertSame(arena, arena.getAvailableArena());

        manager.releaseBotArena(arena, first);
        manager.releaseBotArena(arena, second);
        assertEquals(0, manager.getBotLeaseCount());
    }

    @Test
    void humanMatchCanStartInNonBuildArenaWhileBotLeaseRuns() {
        NormalLadder ladder = ladder("share-human", LadderType.BASIC);
        Arena arena = Fixtures.arena("share-human-arena", ladder);
        ArenaManager manager = ArenaManager.getInstance();
        UUID session = UUID.randomUUID();

        assertTrue(manager.tryAcquireBotArena(arena, session));
        // Queue and duel matches reserve the arena through beginHumanStart in Match.start.
        assertTrue(manager.beginHumanStart(arena));
        manager.endHumanStart(arena);

        manager.releaseBotArena(arena, session);
    }

    @Test
    void buildArenaLeaseStaysExclusive() {
        NormalLadder ladder = ladder("share-build", LadderType.BUILD);
        Arena build = Fixtures.buildArena("share-build-arena", ladder);
        ArenaManager manager = ArenaManager.getInstance();
        UUID first = UUID.randomUUID();
        UUID second = UUID.randomUUID();

        assertTrue(manager.tryAcquireBotArena(build, first));
        assertFalse(manager.tryAcquireBotArena(build, second));
        assertFalse(manager.beginHumanStart(build));
        // No copies exist, so the busy build arena offers no arena to the next bot match.
        assertEquals(
                "NO-ARENA", plugin.getBotManager().arenaDenial(ladder, build).errorKey());

        manager.releaseBotArena(build, first);
        assertTrue(manager.tryAcquireBotArena(build, second));
        manager.releaseBotArena(build, second);
    }

    @Test
    void botLeaseHoldsSpawnChunksUntilReleased() {
        NormalLadder ladder = ladder("lease-chunks", LadderType.BASIC);
        Arena arena = Fixtures.arena("lease-chunks-arena", ladder);
        TestWorld world = (TestWorld) ArenaWorldUtil.getArenasWorld();
        ArenaManager manager = ArenaManager.getInstance();
        UUID session = UUID.randomUUID();
        assertFalse(hasAnySpawnTicket(world, arena), "idle arena holds no tickets");

        assertTrue(manager.tryAcquireBotArena(arena, session));
        assertTrue(hasSpawnTickets(world, arena), "leased arena holds its spawn chunks");
        int ringX = (arena.getCuboid().getLowerX() >> 4) - 1;
        int ringZ = (arena.getCuboid().getLowerZ() >> 4) - 1;
        assertTrue(world.hasPluginTicket(ringX, ringZ), "lease holds the ring around the arena");

        manager.releaseBotArena(arena, session);
        assertFalse(world.hasPluginTicket(ringX, ringZ), "release drops the ring");
        assertFalse(hasAnySpawnTicket(world, arena), "released lease drops its tickets");
        manager.releaseBotArena(arena, session);
        assertFalse(hasAnySpawnTicket(world, arena), "second release is a no-op");
    }

    @Test
    void sharedArenaKeepsSpawnChunksUntilTheLastLeaseEnds() {
        NormalLadder ladder = ladder("lease-chunks-shared", LadderType.BASIC);
        Arena arena = Fixtures.arena("lease-chunks-shared-arena", ladder);
        TestWorld world = (TestWorld) ArenaWorldUtil.getArenasWorld();
        ArenaManager manager = ArenaManager.getInstance();
        UUID first = UUID.randomUUID();
        UUID second = UUID.randomUUID();
        assertTrue(manager.tryAcquireBotArena(arena, first));
        assertTrue(manager.tryAcquireBotArena(arena, second));

        manager.releaseBotArena(arena, first);
        assertTrue(hasSpawnTickets(world, arena), "second lease still holds the spawn chunks");
        manager.releaseBotArena(arena, second);
        assertFalse(hasAnySpawnTicket(world, arena));
    }

    @Test
    void leaseChunksLoadedNeedsTheWholeArenaAndItsRing() {
        NormalLadder ladder = ladder("lease-loaded", LadderType.BASIC);
        Arena arena = Fixtures.arena("lease-loaded-arena", ladder);
        World world = arena.getCuboid().getWorld();
        UUID session = UUID.randomUUID();
        assertTrue(ArenaManager.getInstance().tryAcquireBotArena(arena, session));
        assertTrue(ArenaManager.leaseChunksLoaded(arena), "lease loads the arena and its ring");

        int ringX = (arena.getCuboid().getUpperX() >> 4) + 1;
        int ringZ = (arena.getCuboid().getUpperZ() >> 4) + 1;
        world.unloadChunk(ringX, ringZ, true);
        assertFalse(ArenaManager.leaseChunksLoaded(arena), "an unloaded ring chunk is not ready");
        world.getChunkAt(ringX, ringZ);
        assertTrue(ArenaManager.leaseChunksLoaded(arena));
        ArenaManager.getInstance().releaseBotArena(arena, session);
    }

    @Test
    void onlyParticipantChunkUnloadClosesBotMatch() throws ReflectiveOperationException {
        NormalLadder ladder = ladder("share-chunk", LadderType.BASIC);
        Arena arena = Fixtures.arena("share-chunk-arena", ladder);
        PlayerMock human = join("ChunkShareHuman");
        humans.add(human);
        human.teleport(arena.getPosition1());
        BotMatch match = manualMatch(human, ladder, arena);
        setState(match, BotMatch.State.LIVE);

        World world = arena.getPosition1().getWorld();
        int chunkX = arena.getPosition1().getBlockX() >> 4;
        int chunkZ = arena.getPosition1().getBlockZ() >> 4;
        Chunk empty = world.getChunkAt(chunkX + 3, chunkZ);
        server.getPluginManager().callEvent(new ChunkUnloadEvent(empty));
        assertEquals(BotMatch.State.LIVE, match.getState());

        Chunk participant = arena.getPosition1().getChunk();
        server.getPluginManager().callEvent(new ChunkUnloadEvent(participant));
        assertNotEquals(BotMatch.State.LIVE, match.getState());
    }

    @Test
    void bodyStaysHittableAndSkipsOnlyOtherMatches() throws ReflectiveOperationException {
        NormalLadder ladder = ladder("share-collision", LadderType.BASIC);
        Arena arena = Fixtures.arena("share-collision-arena", ladder);
        PlayerMock ownHuman = join("CollisionHumanA");
        PlayerMock otherHuman = join("CollisionHumanB");
        humans.add(ownHuman);
        humans.add(otherHuman);
        PlayerMock ownBody = server.addPlayer("CollisionBodyA");
        PlayerMock otherBody = server.addPlayer("CollisionBodyB");
        humans.add(ownBody);
        humans.add(otherBody);

        BotMatch own = manualMatch(ownHuman, ladder, arena);
        setSlotActor(own, ownBody);
        invokeIsolateBodies(own);
        BotMatch other = manualMatch(otherHuman, ladder, arena);
        setSlotActor(other, otherBody);
        invokeIsolateBodies(other);

        assertTrue(ownBody.isCollidable());
        assertTrue(otherBody.isCollidable());
        assertFalse(ownBody.getCollidableExemptions().contains(ownHuman.getUniqueId()));
        assertTrue(ownBody.getCollidableExemptions().contains(otherHuman.getUniqueId()));
        assertTrue(ownBody.getCollidableExemptions().contains(otherBody.getUniqueId()));
        assertTrue(otherBody.getCollidableExemptions().contains(ownHuman.getUniqueId()));
        assertTrue(otherBody.getCollidableExemptions().contains(ownBody.getUniqueId()));
        assertFalse(otherBody.getCollidableExemptions().contains(otherHuman.getUniqueId()));
    }

    private static NormalLadder ladder(String name, LadderType type) {
        NormalLadder ladder = Fixtures.ladder(name, type, WeightClassType.UNRANKED);
        ladder.getMatchTypes().add(MatchType.BOT);
        return ladder;
    }

    private static boolean hasSpawnTickets(TestWorld world, Arena arena) {
        return world.hasPluginTicket(
                        arena.getPosition1().getBlockX() >> 4,
                        arena.getPosition1().getBlockZ() >> 4)
                && world.hasPluginTicket(
                        arena.getPosition2().getBlockX() >> 4,
                        arena.getPosition2().getBlockZ() >> 4);
    }

    private static boolean hasAnySpawnTicket(TestWorld world, Arena arena) {
        return world.hasPluginTicket(
                        arena.getPosition1().getBlockX() >> 4,
                        arena.getPosition1().getBlockZ() >> 4)
                || world.hasPluginTicket(
                        arena.getPosition2().getBlockX() >> 4,
                        arena.getPosition2().getBlockZ() >> 4);
    }

    private BotMatch manualMatch(PlayerMock human, NormalLadder ladder, Arena arena)
            throws ReflectiveOperationException {
        BotMatch match = new BotMatch(
                plugin.getBotManager(), human, ladder, arena, UUID.randomUUID(), 1, null, OPTIONS, 200, 600);
        activeMatches().put(human.getUniqueId(), match);
        matches.add(match);
        return match;
    }

    private void setSlotActor(BotMatch match, PlayerMock body) throws ReflectiveOperationException {
        Method method =
                BotMatch.class.getDeclaredMethod("setSlotActor", int.class, BotOpponent.class, BotIdentity.Token.class);
        method.setAccessible(true);
        method.invoke(match, 0, new TestOpponent(body), null);
    }

    private static void invokeIsolateBodies(BotMatch match) throws ReflectiveOperationException {
        Method method = BotMatch.class.getDeclaredMethod("isolateBodies");
        method.setAccessible(true);
        method.invoke(match);
    }

    private static void setState(BotMatch match, BotMatch.State state) throws ReflectiveOperationException {
        Field field = BotMatch.class.getDeclaredField("state");
        field.setAccessible(true);
        field.set(match, state);
    }

    @SuppressWarnings("unchecked")
    private Map<UUID, BotMatch> activeMatches() throws ReflectiveOperationException {
        Field active = BotManager.class.getDeclaredField("active");
        active.setAccessible(true);
        return (Map<UUID, BotMatch>) active.get(plugin.getBotManager());
    }

    private record TestOpponent(PlayerMock player) implements BotOpponent {
        @Override
        public Player getPlayer() {
            return player;
        }

        @Override
        public void tick(BotFightView view) {}

        @Override
        public void pause() {}

        @Override
        public void show(Player viewer) {}

        @Override
        public void hide(Player viewer) {}

        @Override
        public void remove() {}
    }
}
