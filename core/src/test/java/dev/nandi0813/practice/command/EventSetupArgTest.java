package dev.nandi0813.practice.command;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.nandi0813.practice.manager.fight.event.EventManager;
import dev.nandi0813.practice.manager.fight.event.enums.EventType;
import dev.nandi0813.practice.manager.fight.event.events.onevsall.juggernaut.JuggernautData;
import dev.nandi0813.practice.testkit.PluginTestBase;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

final class EventSetupArgTest extends PluginTestBase {

    @Test
    void kitCommandsFollowTheEventType() {
        PlayerMock op = join("EvArg");
        op.setOp(true);
        JuggernautData juggernaut =
                (JuggernautData) EventManager.getInstance().getEventData().get(EventType.JUGGERNAUT);
        messages(op);

        op.performCommand("event jn setkit players");
        assertTrue(messages(op).getFirst().contains("Players"));
        assertTrue(juggernaut.getPlayerKitData().isSet());
        assertFalse(juggernaut.getJuggernautKitData().isSet());

        op.performCommand("event lms setkit");
        assertTrue(messages(op).getFirst().contains("LMS"));

        op.performCommand("event oitc setkit");
        assertTrue(messages(op).size() > 1, "no kit for OITC, so the help is shown");

        assertEquals(
                List.of("disable", "enable"),
                plugin.getCommand("event").tabComplete(op, "event", new String[] {"oitc", ""}));
        quit(op);
    }
}
