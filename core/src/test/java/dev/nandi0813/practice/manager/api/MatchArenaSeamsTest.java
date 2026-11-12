package dev.nandi0813.practice.manager.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.nandi0813.api.Event.Match.MatchBlockChangeEvent;
import dev.nandi0813.api.Interface.BotOptions;
import dev.nandi0813.practice.manager.arena.arenas.Arena;
import dev.nandi0813.practice.manager.arena.arenas.interfaces.NormalArena;
import dev.nandi0813.practice.manager.fight.match.enums.MatchType;
import dev.nandi0813.practice.manager.fight.match.type.bot.BotMatch;
import dev.nandi0813.practice.manager.fight.util.ChangedBlock;
import dev.nandi0813.practice.manager.ladder.abstraction.normal.NormalLadder;
import dev.nandi0813.practice.manager.ladder.enums.LadderType;
import dev.nandi0813.practice.manager.ladder.enums.WeightClassType;
import dev.nandi0813.practice.testkit.Fixtures;
import dev.nandi0813.practice.testkit.PluginTestBase;
import dev.nandi0813.practice.util.Cuboid;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.bukkit.block.Block;
import org.bukkit.event.EventPriority;
import org.bukkit.event.HandlerList;
import org.bukkit.event.Listener;
import org.bukkit.util.BoundingBox;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

@Tag("plugin")
class MatchArenaSeamsTest extends PluginTestBase {

    private static final BotOptions OPTIONS = new BotOptions("test", Map.of());

    private final Listener recorder = new Listener() {};
    private final List<PlayerMock> humans = new ArrayList<>();

    @AfterEach
    void tearDown() {
        HandlerList.unregisterAll(recorder);
        for (PlayerMock human : humans) if (human.isOnline()) quit(human);
        humans.clear();
    }

    @Test
    void blockChangeEventFiresForEveryRecordedChange() {
        NormalLadder ladder = ladder("seam-events", LadderType.BASIC);
        Arena arena = Fixtures.arena("seam-events-arena", ladder);
        BotMatch match = manualMatch("SeamEventsHuman", ladder, arena);
        List<MatchBlockChangeEvent> events = recordBlockChanges();
        Block block = arena.getPosition1().getBlock();

        match.addBlockChange(new ChangedBlock(block));
        match.addBlockChange(new ChangedBlock(block));

        assertEquals(2, events.size());
        assertSame(match, events.getFirst().getMatch());
        assertEquals(block, events.getFirst().getBlock());
    }

    @Test
    void rollbackDoesNotFireBlockChangeEvent() {
        NormalLadder ladder = ladder("seam-rollback", LadderType.BASIC);
        Arena arena = Fixtures.arena("seam-rollback-arena", ladder);
        BotMatch match = manualMatch("SeamRollbackHuman", ladder, arena);
        List<MatchBlockChangeEvent> events = recordBlockChanges();
        match.addBlockChange(new ChangedBlock(arena.getPosition1().getBlock()));
        events.clear();

        match.getFightChange().rollbackOwnedChangesNow();

        assertTrue(events.isEmpty());
    }

    @Test
    void matchInCopyReportsTheOriginalArenaAndItsLayout() {
        NormalLadder ladder = ladder("seam-copy", LadderType.BUILD);
        Arena build = Fixtures.buildArena("seam-copy-arena", 1, ladder);
        NormalArena copy = build.getCopies().getFirst();
        BotMatch match = manualMatch("SeamCopyHuman", ladder, copy);
        Cuboid cuboid = copy.getCuboid();

        assertEquals("seam-copy-arena_1", match.getArenaName());
        assertEquals("seam-copy-arena", match.getOriginalArenaName());
        assertEquals(cuboid.getWorld(), match.getArenaWorld());
        assertEquals(
                new BoundingBox(
                        cuboid.getLowerX(),
                        cuboid.getLowerY(),
                        cuboid.getLowerZ(),
                        cuboid.getUpperX() + 1,
                        cuboid.getUpperY() + 1,
                        cuboid.getUpperZ() + 1),
                match.getArenaBounds());
        assertTrue(match.isBuildArena());
    }

    private NormalLadder ladder(String name, LadderType type) {
        NormalLadder ladder = Fixtures.ladder(name, type, WeightClassType.UNRANKED);
        ladder.getMatchTypes().add(MatchType.BOT);
        return ladder;
    }

    private BotMatch manualMatch(String humanName, NormalLadder ladder, NormalArena arena) {
        PlayerMock human = join(humanName);
        humans.add(human);
        return new BotMatch(
                plugin.getBotManager(), human, ladder, arena, UUID.randomUUID(), 1, null, OPTIONS, 200, 600);
    }

    private List<MatchBlockChangeEvent> recordBlockChanges() {
        List<MatchBlockChangeEvent> events = new ArrayList<>();
        server.getPluginManager()
                .registerEvent(
                        MatchBlockChangeEvent.class,
                        recorder,
                        EventPriority.MONITOR,
                        (listener, event) -> events.add((MatchBlockChangeEvent) event),
                        plugin);
        return events;
    }
}
