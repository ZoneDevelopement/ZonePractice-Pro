package dev.nandi0813.practice.manager.fight.event;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.nandi0813.practice.ZonePractice;
import dev.nandi0813.practice.manager.fight.event.enums.EventStatus;
import dev.nandi0813.practice.manager.fight.event.enums.EventType;
import dev.nandi0813.practice.manager.fight.event.events.onevsall.tnttag.TNTTag;
import dev.nandi0813.practice.manager.fight.event.events.onevsall.tnttag.TNTTagData;
import dev.nandi0813.practice.manager.fight.event.interfaces.Event;
import dev.nandi0813.practice.testkit.Fixtures;
import dev.nandi0813.practice.testkit.PluginTestBase;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

final class TNTTagEventTest extends PluginTestBase {

    static TNTTagData data;

    @BeforeAll
    static void setUpEvent() throws IOException {
        data = Fixtures.tntTagEvent();
    }

    @AfterEach
    void stopEvents() {
        for (Event ev : new ArrayList<>(EventManager.getInstance().getEvents())) {
            if (ev.getStatus() == EventStatus.COLLECTING) ev.stopQueue();
        }
        tickUntil(() -> EventManager.getInstance().getEvents().isEmpty(), 2000, "events ended");
    }

    private static Event startTntTag() {
        EventManager.getInstance().startEvent(null, EventType.TNTTAG);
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
    void roundStartKeepsSpeedAndResistanceAndTheTagger() {
        Event ev = startTntTag();
        List<PlayerMock> players = new ArrayList<>();
        players.add(joinEvent("TtA1"));
        players.add(joinEvent("TtA2"));
        players.add(joinEvent("TtA3"));
        tickUntil(() -> ev.getStatus() == EventStatus.LIVE, 400, "event live");

        TNTTag tnt = (TNTTag) ev;
        // Round 2 starts with no tagged players left, as after the round-end kills.
        tnt.setTaggedPlayers(new ArrayList<>());
        tnt.nextRound(true);
        tick(3);

        for (PlayerMock p : players) {
            assertTrue(p.hasPotionEffect(PotionEffectType.SPEED), p.getName() + " has speed");
            assertTrue(p.hasPotionEffect(PotionEffectType.RESISTANCE), p.getName() + " has resistance");
        }
        assertFalse(tnt.getTaggedPlayers().isEmpty(), "a tagger was chosen");
        for (Player tagged : tnt.getTaggedPlayers()) {
            PotionEffect speed = tagged.getPotionEffect(PotionEffectType.SPEED);
            assertNotNull(speed, tagged.getName() + " has speed");
            assertEquals(3, speed.getAmplifier(), tagged.getName() + " has speed III");
        }
        for (PlayerMock p : players) quit(p);
    }
}
