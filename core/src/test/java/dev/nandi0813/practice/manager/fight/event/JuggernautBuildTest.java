package dev.nandi0813.practice.manager.fight.event;

import static dev.nandi0813.practice.util.PermanentConfig.PLACED_IN_FIGHT;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.nandi0813.practice.ZonePractice;
import dev.nandi0813.practice.manager.arena.util.ArenaWorldUtil;
import dev.nandi0813.practice.manager.fight.event.enums.EventStatus;
import dev.nandi0813.practice.manager.fight.event.enums.EventType;
import dev.nandi0813.practice.manager.fight.event.events.onevsall.juggernaut.Juggernaut;
import dev.nandi0813.practice.manager.fight.event.events.onevsall.juggernaut.JuggernautData;
import dev.nandi0813.practice.manager.fight.event.interfaces.Event;
import dev.nandi0813.practice.manager.fight.util.BlockUtil;
import dev.nandi0813.practice.testkit.Blocks;
import dev.nandi0813.practice.testkit.Fixtures;
import dev.nandi0813.practice.testkit.PluginTestBase;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

final class JuggernautBuildTest extends PluginTestBase {

    static JuggernautData data;

    @BeforeAll
    static void setUpEvent() throws IOException {
        data = Fixtures.juggernaut();
    }

    @AfterEach
    void stopEvents() {
        for (Event ev : new ArrayList<>(EventManager.getInstance().getEvents())) {
            if (ev.getStatus() == EventStatus.COLLECTING) ev.stopQueue();
            else ev.endEvent();
        }
        tickUntil(() -> EventManager.getInstance().getEvents().isEmpty(), 2000, "events ended");
        data.setBuild(false);
    }

    private static PlayerMock joinEvent(String name) {
        PlayerMock p = join(name);
        p.addAttachment(ZonePractice.getInstance(), "zpp.event.join", true);
        p.performCommand("event join");
        tick(2);
        return p;
    }

    private static Event startLiveJuggernaut(String prefix, List<PlayerMock> players) {
        EventManager.getInstance().startEvent(null, EventType.JUGGERNAUT);
        tick(2);
        Event ev = EventManager.getInstance().getEvents().get(0);
        for (int i = 1; i <= 3; i++) players.add(joinEvent(prefix + i));
        tickUntil(() -> ev.getStatus() == EventStatus.LIVE, 400, "event live");
        return ev;
    }

    private static void endAndQuit(Event ev, List<PlayerMock> players) {
        ev.endEvent();
        tickUntil(() -> !EventManager.getInstance().getEvents().contains(ev), 2000, "event ended");
        for (PlayerMock p : players) quit(p);
    }

    @Test
    void placeAllowedOnlyWhenBuildOn() {
        World world = ArenaWorldUtil.getArenasWorld();
        List<PlayerMock> players = new ArrayList<>();

        data.setBuild(true);
        Event ev = startLiveJuggernaut("JgA", players);
        PlayerMock p = players.get(0);
        assertFalse(
                Blocks.place(p, Material.STONE, new Location(world, 7000, 65, 10))
                        .isCancelled(),
                "inside cuboid");
        assertTrue(
                Blocks.place(p, Material.STONE, new Location(world, 6900, 65, 10))
                        .isCancelled(),
                "outside cuboid");
        endAndQuit(ev, players);

        data.setBuild(false);
        players.clear();
        ev = startLiveJuggernaut("JgB", players);
        p = players.get(0);
        assertTrue(
                Blocks.place(p, Material.STONE, new Location(world, 7005, 65, 10))
                        .isCancelled(),
                "build off");
        endAndQuit(ev, players);
    }

    @Test
    void breakOnlyPlacedBlocks() {
        World world = ArenaWorldUtil.getArenasWorld();
        List<PlayerMock> players = new ArrayList<>();

        data.setBuild(true);
        Event ev = startLiveJuggernaut("JgC", players);
        PlayerMock p = players.get(0);

        Block arenaBlock = new Location(world, 7010, 65, 10).getBlock();
        arenaBlock.setType(Material.STONE);
        assertTrue(Blocks.breakBlock(p, arenaBlock).isCancelled(), "untagged arena block stays");
        assertEquals(Material.STONE, arenaBlock.getType());

        Block placed = new Location(world, 7011, 65, 10).getBlock();
        placed.setType(Material.STONE);
        BlockUtil.setMetadata(placed, PLACED_IN_FIGHT, ev);
        assertFalse(Blocks.breakBlock(p, placed).isCancelled(), "block placed in the event can be broken");

        endAndQuit(ev, players);
    }

    @Test
    void juggernautQuittingEndsTheEventForTheAttackers() {
        List<PlayerMock> players = new ArrayList<>();
        Event ev = startLiveJuggernaut("JgD", players);
        Player juggernaut = ((Juggernaut) ev).getJuggernaut();

        quit((PlayerMock) juggernaut);
        players.remove(juggernaut);

        assertEquals(EventStatus.END, ev.getStatus(), "event ends with two attackers left");
        assertTrue(players.contains(ev.getWinner()), "an attacker wins");
        endAndQuit(ev, players);
    }

    @Test
    void attackerQuittingKeepsTheEventRunning() {
        List<PlayerMock> players = new ArrayList<>();
        Event ev = startLiveJuggernaut("JgE", players);
        Player juggernaut = ((Juggernaut) ev).getJuggernaut();
        PlayerMock attacker =
                players.stream().filter(p -> p != juggernaut).findFirst().orElseThrow();

        quit(attacker);
        players.remove(attacker);

        assertEquals(EventStatus.LIVE, ev.getStatus());
        endAndQuit(ev, players);
    }

    @Test
    void buildValueSurvivesReload() throws IOException {
        // MockBukkit cannot reload the saved icon's ItemFlag tag, so this checks both directions through the in-memory
        // config.
        JuggernautData saved = new JuggernautData();
        saved.setBuild(true);
        saved.setData();
        assertTrue(saved.getConfig().getBoolean("build"));

        JuggernautData loaded = new JuggernautData();
        loaded.getConfig().set("build", true);
        loaded.getData();
        assertTrue(loaded.isBuild());
        loaded.getConfig().set("build", false);
        loaded.getData();
        assertFalse(loaded.isBuild());
    }
}
