package dev.nandi0813.practice.manager.gui.guis;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

import org.junit.jupiter.api.Test;

final class SpectatorTargetsLayoutTest {

    @Test
    void bodyRowsClampsToOneThroughMax() {
        assertEquals(1, SpectatorTargetsLayout.bodyRows(0, 4));
        assertEquals(2, SpectatorTargetsLayout.bodyRows(5, 4));
        assertEquals(4, SpectatorTargetsLayout.bodyRows(100, 4));
        assertEquals(2, SpectatorTargetsLayout.bodyRows(8, 7));
    }

    @Test
    void teamSlotsFillLeftAndRightHalves() {
        assertEquals(9, SpectatorTargetsLayout.teamSlot(0, 0));
        assertEquals(12, SpectatorTargetsLayout.teamSlot(0, 3));
        assertEquals(18, SpectatorTargetsLayout.teamSlot(0, 4));
        assertEquals(14, SpectatorTargetsLayout.teamSlot(1, 0));
        assertEquals(17, SpectatorTargetsLayout.teamSlot(1, 3));
    }

    @Test
    void teamSlotsNeverUseDividerColumn() {
        for (int side = 0; side < 2; side++) {
            for (int index = 0; index < 16; index++) {
                assertNotEquals(
                        SpectatorTargetsLayout.DIVIDER_COLUMN, SpectatorTargetsLayout.teamSlot(side, index) % 9);
            }
        }
    }

    @Test
    void ffaSlotsStayInsideBorder() {
        assertEquals(10, SpectatorTargetsLayout.ffaSlot(0));
        assertEquals(16, SpectatorTargetsLayout.ffaSlot(6));
        assertEquals(19, SpectatorTargetsLayout.ffaSlot(7));
    }
}
