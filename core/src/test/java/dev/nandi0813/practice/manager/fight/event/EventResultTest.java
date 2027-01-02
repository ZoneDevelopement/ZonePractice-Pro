package dev.nandi0813.practice.manager.fight.event;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.nandi0813.practice.manager.arena.util.ArenaWorldUtil;
import dev.nandi0813.practice.manager.fight.event.enums.EventStatus;
import dev.nandi0813.practice.manager.fight.event.enums.EventType;
import dev.nandi0813.practice.manager.fight.event.events.ffa.oitc.OITC;
import dev.nandi0813.practice.manager.fight.event.events.onevsall.tnttag.TNTTag;
import dev.nandi0813.practice.manager.fight.event.interfaces.Event;
import dev.nandi0813.practice.manager.fight.event.interfaces.EventData;
import dev.nandi0813.practice.manager.fight.event.runnables.DurationRunnable;
import dev.nandi0813.practice.testkit.Fixtures;
import dev.nandi0813.practice.testkit.PluginTestBase;
import java.io.IOException;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

final class EventResultTest extends PluginTestBase {

    @Test
    void oitcWinMessageShowsThePointsAndTheTimerStays() throws IOException {
        World world = ArenaWorldUtil.getArenasWorld();
        EventData data = EventManager.getInstance().getEventData().get(EventType.OITC);
        data.setCuboidLoc1(new Location(world, 8980, 50, -20));
        data.setCuboidLoc2(new Location(world, 9020, 80, 20));
        data.addSpawn(new Location(world, 9000, 64, 0));
        data.setMinPlayer(2);
        data.setWaitBeforeStart(3);
        data.setEnabled(true);

        PlayerMock winner = join("ErA1");
        PlayerMock loser = join("ErA2");
        OITC event = (OITC) startLive(EventType.OITC, winner, loser);
        event.givePoints(winner, 10);
        DurationRunnable timer = event.getDurationRunnable();
        messages(winner);

        event.removePlayer(loser, false);

        assertEquals(EventStatus.END, event.getStatus());
        assertSame(winner, event.getWinner());
        int points = event.getPlayerPoints().get(winner);
        assertTrue(
                messages(winner).stream().anyMatch(m -> m.contains(winner.getName()) && m.contains(points + "")),
                "win message with points");
        assertSame(timer, event.getDurationRunnable(), "the end screen keeps the final time");
        finish(event, winner, loser);
    }

    @Test
    void tntTagReplacesAFinishedTimer() throws IOException {
        Fixtures.tntTagEvent();
        PlayerMock a = join("ErB1");
        PlayerMock b = join("ErB2");
        Event event = startLive(EventType.TNTTAG, a, b);

        DurationRunnable timer = event.getDurationRunnable();
        assertSame(timer, event.getDurationRunnable());
        timer.cancel();
        assertNotSame(timer, event.getDurationRunnable());

        event.endEvent();
        finish(event, a, b);
    }

    @Test
    void quittingTntTagPlayerPassesTheTag() throws IOException {
        Fixtures.tntTagEvent();
        PlayerMock a = join("ErD1");
        PlayerMock b = join("ErD2");
        PlayerMock c = join("ErD3");
        TNTTag event = (TNTTag) startLive(EventType.TNTTAG, a, b, c);
        PlayerMock tagged = (PlayerMock) event.getTaggedPlayers().getFirst();
        PlayerMock other = tagged == a ? b : a;
        messages(other);

        quit(tagged);

        assertEquals(1, event.getTaggedPlayers().size());
        assertTrue(event.getPlayers().contains(event.getTaggedPlayers().getFirst()));
        assertTrue(messages(other).stream().anyMatch(m -> m.startsWith("Since " + tagged.getName())));
        event.endEvent();
        finish(
                event,
                a == tagged
                        ? new PlayerMock[] {b, c}
                        : b == tagged ? new PlayerMock[] {a, c} : new PlayerMock[] {a, b});
    }

    @Test
    void dropsAreAllowedInSumoButNotInBrackets() {
        PlayerMock player = join("ErC1");
        assertFalse(dropCancelled(EventType.SUMO, player));
        assertTrue(dropCancelled(EventType.BRACKETS, player));
        quit(player);
    }

    private static boolean dropCancelled(EventType type, PlayerMock player) {
        PlayerDropItemEvent drop = new PlayerDropItemEvent(
                player, player.getWorld().dropItem(player.getLocation(), new ItemStack(Material.STONE)));
        EventManager.getInstance().getEventListeners().get(type).onPlayerDropItem(null, drop);
        return drop.isCancelled();
    }

    private static Event startLive(EventType type, PlayerMock... players) {
        EventManager.getInstance().startEvent(null, type);
        Event event = EventManager.getInstance().getEvents().getFirst();
        for (PlayerMock player : players) event.addPlayer(player);
        tickUntil(() -> event.getStatus() == EventStatus.LIVE, 800, "event live");
        return event;
    }

    private static void finish(Event event, PlayerMock... players) {
        tickUntil(() -> !EventManager.getInstance().getEvents().contains(event), 400, "event removed");
        for (PlayerMock player : players) quit(player);
    }
}
