package dev.nandi0813.practice.manager.fight.util;

import static org.junit.jupiter.api.Assertions.*;

import dev.nandi0813.practice.ZonePractice;
import dev.nandi0813.practice.testkit.PluginTestBase;
import java.util.List;
import org.bukkit.Location;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.Entity;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

class EntityHiderRemovalTest extends PluginTestBase {

    @Test
    void removingEntityPrunesEmptyObserverRowsAndRetainsOtherColumns() {
        PlayerMock first = join("HideFirst"), second = join("HideSecond"), third = join("HideThird");
        EntityHider hider = ZonePractice.getEntityHider();
        Location location = first.getLocation();
        Entity removed = location.getWorld().spawn(location, ArmorStand.class);
        Entity retained = location.getWorld().spawn(location, ArmorStand.class);
        try {
            hider.hideEntity(first, removed);
            hider.hideEntity(second, removed);
            hider.hideEntity(third, retained);
            assertDoesNotThrow(() -> hider.removeEntity(removed));
            assertFalse(hider.observerEntityMap.containsColumn(removed.getEntityId()));
            assertFalse(hider.observerEntityMap.containsRow(first.getEntityId()));
            assertFalse(hider.observerEntityMap.containsRow(second.getEntityId()));
            assertTrue(hider.getMembership(third, retained.getEntityId()));
        } finally {
            hider.observerEntityMap.clear();
            removed.remove();
            retained.remove();
            for (PlayerMock player : List.of(first, second, third)) quit(player);
        }
    }
}
