package dev.nandi0813.practice.manager.ladder.enums;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

final class ItemPickupModeTest {

    @Test
    void parseMapsOldBooleanFiles() {
        assertEquals(ItemPickupMode.ENABLED, ItemPickupMode.parse(true));
        assertEquals(ItemPickupMode.WHITELIST, ItemPickupMode.parse(false));
    }

    @Test
    void parseReadsModeNamesIgnoringCase() {
        assertEquals(ItemPickupMode.PLAYER_DROPS, ItemPickupMode.parse("player_drops"));
    }

    @Test
    void parseFallsBackToEnabled() {
        assertEquals(ItemPickupMode.ENABLED, ItemPickupMode.parse("junk"));
        assertEquals(ItemPickupMode.ENABLED, ItemPickupMode.parse(null));
    }

    @Test
    void nextWrapsAroundToEnabled() {
        assertEquals(ItemPickupMode.ENABLED, ItemPickupMode.WHITELIST.next());
    }
}
