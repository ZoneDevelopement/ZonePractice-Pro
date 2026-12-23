package dev.nandi0813.practice.manager.fight.event;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.nandi0813.practice.ZonePractice;
import dev.nandi0813.practice.manager.arena.util.ArenaWorldUtil;
import dev.nandi0813.practice.manager.fight.event.enums.EventStatus;
import dev.nandi0813.practice.manager.fight.event.enums.EventType;
import dev.nandi0813.practice.manager.fight.event.events.duel.interfaces.DuelEvent;
import dev.nandi0813.practice.manager.fight.event.events.duel.interfaces.DuelFight;
import dev.nandi0813.practice.manager.fight.event.events.duel.sumo.SumoData;
import dev.nandi0813.practice.manager.fight.event.interfaces.Event;
import dev.nandi0813.practice.manager.fight.util.ChangedBlock;
import dev.nandi0813.practice.manager.profile.ProfileManager;
import dev.nandi0813.practice.manager.profile.enums.ProfileStatus;
import dev.nandi0813.practice.testkit.Fixtures;
import dev.nandi0813.practice.testkit.PluginTestBase;
import dev.nandi0813.practice.testkit.TestWorld;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

final class SumoEventTest extends PluginTestBase {

    static SumoData data;

    @BeforeAll
    static void setUpEvent() throws IOException {
        data = Fixtures.sumoEvent();
    }

    @AfterEach
    void stopEvents() {
        for (Event ev : new ArrayList<>(EventManager.getInstance().getEvents())) {
            if (ev.getStatus() == EventStatus.COLLECTING) ev.stopQueue();
        }
        tickUntil(() -> EventManager.getInstance().getEvents().isEmpty(), 2000, "events ended");
        data.setMaxQueueTime(600);
    }

    private static Event startSumo() {
        EventManager.getInstance().startEvent(null, EventType.SUMO);
        tick(2);
        return EventManager.getInstance().getEvents().get(0);
    }

    private static PlayerMock joinEvent(String name) {
        PlayerMock p = join(name);
        p.addAttachment(ZonePractice.getInstance(), "zpp.event.join", true);
        p.performCommand("event join");
        tick(2);
        return p;
    }

    @Test
    void joinPutsThePlayerInTheQueue() {
        Event ev = startSumo();
        PlayerMock p = joinEvent("EvA1");
        assertTrue(ev.getPlayers().contains(p));
        assertEquals(
                ProfileStatus.QUEUE, ProfileManager.getInstance().getProfile(p).getStatus());
        assertEquals(EventStatus.COLLECTING, ev.getStatus());
        quit(p);
        tick(2);
        assertFalse(ev.getPlayers().contains(p));
    }

    @Test
    void queueTimeoutCancelsTheEvent() {
        data.setMaxQueueTime(2);
        Event ev = startSumo();
        PlayerMock p = joinEvent("EvB1");
        tickUntil(() -> EventManager.getInstance().getEvents().isEmpty(), 200, "queue timed out");
        assertTrue(ev.getPlayers().isEmpty());
        assertEquals(
                ProfileStatus.LOBBY, ProfileManager.getInstance().getProfile(p).getStatus());
        quit(p);
    }

    @Test
    void sumoRunsToAWinner() {
        Event ev = startSumo();
        List<PlayerMock> players = new ArrayList<>();
        players.add(joinEvent("EvC1"));
        players.add(joinEvent("EvC2"));
        players.add(joinEvent("EvC3"));
        tickUntil(() -> ev.getStatus() == EventStatus.LIVE, 400, "event live");
        for (int t = 0; t < 3000 && EventManager.getInstance().getEvents().contains(ev); t++) {
            tick(1);
            if (ev.getStatus() == EventStatus.LIVE && t % 40 == 0 && ev instanceof DuelEvent de) {
                for (PlayerMock p : players) {
                    if (de.getFight(p) != null) {
                        Location loc = p.getLocation().clone();
                        loc.clone().subtract(0, 1, 0).getBlock().setType(Material.WATER);
                        p.simulatePlayerMove(loc.clone().add(0.1, 0, 0));
                        break;
                    }
                }
            }
        }
        assertFalse(EventManager.getInstance().getEvents().contains(ev), "event ended");
        for (PlayerMock p : players) {
            assertEquals(
                    ProfileStatus.LOBBY,
                    ProfileManager.getInstance().getProfile(p).getStatus());
        }
        assertTrue(ev.getPlayers().size() <= 1);
        for (PlayerMock p : players) quit(p);
    }

    @Test
    void nextRoundWaitsForRollback() {
        Event ev = startSumo();
        List<PlayerMock> players = new ArrayList<>();
        players.add(joinEvent("EvE1"));
        players.add(joinEvent("EvE2"));
        players.add(joinEvent("EvE3"));
        tickUntil(() -> ev.getStatus() == EventStatus.LIVE, 400, "event live");
        DuelEvent duel = (DuelEvent) ev;
        assertEquals(1, duel.getRound());

        // Outside the spawn chunks, so unloading it leaves the fighters alone.
        TestWorld world = (TestWorld) ArenaWorldUtil.getArenasWorld();
        Block block = new Location(world, 5010, 65, 10).getBlock();
        ev.getFightChange().addBlockChange(new ChangedBlock(block));
        block.setType(Material.STONE);
        world.setDeferAsyncLoads(true);
        try {
            world.unloadChunk(block.getX() >> 4, block.getZ() >> 4, false);
            PlayerMock loser = players.stream()
                    .filter(p -> duel.getFight(p) != null)
                    .findFirst()
                    .orElseThrow();
            duel.killPlayer(loser, false);
            tickUntil(() -> duel.getFights().isEmpty(), 1200, "round 1 fight finished");
            tick(40);
            assertEquals(1, duel.getRound(), "next round waits for the rollback");
            world.completeAsyncLoads();
            tickUntil(() -> duel.getRound() == 2, 400, "next round starts after the rollback");
            assertEquals(Material.AIR, block.getType(), "placed block rolled back");
        } finally {
            world.setDeferAsyncLoads(false);
            world.completeAsyncLoads();
        }
        for (PlayerMock p : players) quit(p);
    }

    @Test
    void quitDuringTheRollbackEndsTheEvent() {
        Event ev = startSumo();
        List<PlayerMock> players = new ArrayList<>();
        players.add(joinEvent("EvF1"));
        players.add(joinEvent("EvF2"));
        players.add(joinEvent("EvF3"));
        tickUntil(() -> ev.getStatus() == EventStatus.LIVE, 400, "event live");
        DuelEvent duel = (DuelEvent) ev;

        TestWorld world = (TestWorld) ArenaWorldUtil.getArenasWorld();
        Block block = new Location(world, 5010, 65, 10).getBlock();
        ev.getFightChange().addBlockChange(new ChangedBlock(block));
        block.setType(Material.STONE);
        world.setDeferAsyncLoads(true);
        try {
            world.unloadChunk(block.getX() >> 4, block.getZ() >> 4, false);
            PlayerMock loser = players.stream()
                    .filter(p -> duel.getFight(p) != null)
                    .findFirst()
                    .orElseThrow();
            duel.killPlayer(loser, false);
            tickUntil(() -> duel.getFights().isEmpty(), 1200, "round 1 fight finished");
            quit((PlayerMock) ev.getPlayers().getFirst());
            world.completeAsyncLoads();
            tickUntil(
                    () -> !EventManager.getInstance().getEvents().contains(ev), 400, "event ended after the rollback");
        } finally {
            world.setDeferAsyncLoads(false);
            world.completeAsyncLoads();
        }
        for (PlayerMock p : players) if (p.isOnline()) quit(p);
    }

    @Test
    void roundTimerResetsWhenARoundEndsEarly() {
        Event ev = startSumo();
        List<PlayerMock> players = new ArrayList<>();
        players.add(joinEvent("EvG1"));
        players.add(joinEvent("EvG2"));
        players.add(joinEvent("EvG3"));
        players.add(joinEvent("EvG4"));
        tickUntil(() -> ev.getStatus() == EventStatus.LIVE, 400, "event live");
        DuelEvent duel = (DuelEvent) ev;
        tick(100);

        for (DuelFight fight : new ArrayList<>(duel.getFights()))
            fight.endFight(fight.getPlayers().get(0));
        tickUntil(() -> duel.getRound() == 2 && duel.getStatus() == EventStatus.LIVE, 1200, "round 2 live");

        assertTrue(duel.getDurationRunnable().isRunning(), "round 2 timer running");
        assertTrue(
                Math.abs(duel.getDurationRunnable().getSeconds()
                                - duel.getEventData().getDuration())
                        <= 2,
                "round 2 timer reset, not carried over from round 1");
        for (PlayerMock p : players) if (p.isOnline()) quit(p);
    }

    @Test
    void quitDuringTheEventEndsIt() {
        Event ev = startSumo();
        PlayerMock d1 = joinEvent("EvD1");
        PlayerMock d2 = joinEvent("EvD2");
        tickUntil(() -> ev.getStatus() == EventStatus.LIVE, 400, "event live");
        quit(d1);
        tickUntil(() -> !EventManager.getInstance().getEvents().contains(ev), 400, "event ended");
        assertEquals(
                ProfileStatus.LOBBY, ProfileManager.getInstance().getProfile(d2).getStatus());
        quit(d2);
    }
}
