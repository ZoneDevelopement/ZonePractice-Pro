package dev.nandi0813.practice.manager.arena.environment;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;

import dev.nandi0813.practice.manager.arena.arenas.Arena;
import dev.nandi0813.practice.testkit.Fixtures;
import dev.nandi0813.practice.testkit.PluginTestBase;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

final class ArenaLocatorBarTest extends PluginTestBase {

    @Test
    void locatorBarSettingLimitsReceiveRangeAndResetRestoresIt() {
        PlayerMock player = join("LocatorBarPlayer");
        Arena hidden = Fixtures.arena("LocatorBarHiddenArena");
        Arena shown = Fixtures.arena("LocatorBarShownArena");
        shown.setLocatorBar(true);

        if (player.getAttribute(Attribute.WAYPOINT_RECEIVE_RANGE) == null) {
            // MockBukkit has no WAYPOINT_RECEIVE_RANGE attribute, so only check that apply and reset run.
            assertDoesNotThrow(() -> ArenaEnvironment.apply(player, hidden));
            assertDoesNotThrow(() -> ArenaEnvironment.apply(player, shown));
            assertDoesNotThrow(() -> ArenaEnvironment.reset(player));
            return;
        }

        AttributeInstance range = player.getAttribute(Attribute.WAYPOINT_RECEIVE_RANGE);
        double defaultRange = range.getDefaultValue();

        ArenaEnvironment.apply(player, hidden);
        assertEquals(0, range.getBaseValue());

        ArenaEnvironment.apply(player, shown);
        assertEquals(defaultRange, range.getBaseValue());

        ArenaEnvironment.apply(player, hidden);
        ArenaEnvironment.reset(player);
        assertEquals(defaultRange, range.getBaseValue());
    }
}
