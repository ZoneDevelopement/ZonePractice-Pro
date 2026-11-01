package dev.nandi0813.practice.manager.fight.util;

import static dev.nandi0813.practice.util.PermanentConfig.PLACED_IN_FIGHT;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.nandi0813.practice.manager.backend.ConfigManager;
import dev.nandi0813.practice.manager.ladder.abstraction.normal.NormalLadder;
import dev.nandi0813.practice.manager.ladder.enums.LadderType;
import dev.nandi0813.practice.manager.ladder.enums.WeightClassType;
import dev.nandi0813.practice.testkit.Fixtures;
import dev.nandi0813.practice.testkit.PluginTestBase;
import java.util.List;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

final class ListenerUtilConfigListsTest extends PluginTestBase {

    private static NormalLadder ladder;

    @BeforeAll
    static void setUpLadder() {
        ladder = Fixtures.ladder("ConfigListsBasic", LadderType.BASIC, WeightClassType.UNRANKED);
    }

    @AfterEach
    void resetLists() {
        ConfigManager.getConfig().set("MATCH-SETTINGS.ITEM-PICKUP-WHITELIST", List.of());
        ConfigManager.getConfig().set("MATCH-SETTINGS.ITEM-PICKUP-PLAYER-DROPS", false);
        ConfigManager.getConfig().set("ARENA.PROTECTED-BLOCKS", List.of());
        ladder.setItemPickup(false);
    }

    @Test
    void pickupAllowedWhenLadderPickupIsOn() {
        ladder.setItemPickup(true);

        assertTrue(ListenerUtil.isPickupAllowed(ladder, Material.STONE, false));
    }

    @Test
    void pickupDeniedWhenLadderPickupIsOffAndListEmpty() {
        ladder.setItemPickup(false);

        assertFalse(ListenerUtil.isPickupAllowed(ladder, Material.DIAMOND_SWORD, false));
    }

    @Test
    void whitelistedMaterialCanBePickedUpWhenLadderPickupIsOff() {
        ladder.setItemPickup(false);
        ConfigManager.getConfig().set("MATCH-SETTINGS.ITEM-PICKUP-WHITELIST", List.of("DIAMOND_SWORD"));

        assertTrue(ListenerUtil.isPickupAllowed(ladder, Material.DIAMOND_SWORD, false));
        assertFalse(ListenerUtil.isPickupAllowed(ladder, Material.STONE, false));
    }

    @Test
    void playerDroppedItemCanBePickedUpWhenPlayerDropsOn() {
        ladder.setItemPickup(false);
        ConfigManager.getConfig().set("MATCH-SETTINGS.ITEM-PICKUP-PLAYER-DROPS", true);

        assertTrue(ListenerUtil.isPickupAllowed(ladder, Material.DIAMOND_SWORD, true));
    }

    @Test
    void blockDropStaysUnpickableWhenPlayerDropsOn() {
        ladder.setItemPickup(false);
        ConfigManager.getConfig().set("MATCH-SETTINGS.ITEM-PICKUP-PLAYER-DROPS", true);

        assertFalse(ListenerUtil.isPickupAllowed(ladder, Material.STONE, false));
    }

    @Test
    void playerDroppedItemStaysUnpickableWhenPlayerDropsOff() {
        ladder.setItemPickup(false);
        ConfigManager.getConfig().set("MATCH-SETTINGS.ITEM-PICKUP-PLAYER-DROPS", false);

        assertFalse(ListenerUtil.isPickupAllowed(ladder, Material.DIAMOND_SWORD, true));
    }

    @Test
    void naturalBlockInProtectedListIsProtected() {
        ConfigManager.getConfig().set("ARENA.PROTECTED-BLOCKS", List.of("BEDROCK"));
        Block block = block(0, 70, 0, Material.BEDROCK);

        assertTrue(ListenerUtil.isProtectedArenaBlock(block));
    }

    @Test
    void playerPlacedBlockInProtectedListIsNotProtected() {
        ConfigManager.getConfig().set("ARENA.PROTECTED-BLOCKS", List.of("BEDROCK"));
        Block block = block(1, 70, 0, Material.BEDROCK);
        BlockUtil.setMetadata(block, PLACED_IN_FIGHT, new Object());

        assertFalse(ListenerUtil.isProtectedArenaBlock(block));
    }

    @Test
    void naturalBlockNotInProtectedListIsNotProtected() {
        ConfigManager.getConfig().set("ARENA.PROTECTED-BLOCKS", List.of("BEDROCK"));
        Block block = block(2, 70, 0, Material.STONE);

        assertFalse(ListenerUtil.isProtectedArenaBlock(block));
    }

    private static Block block(int x, int y, int z, Material material) {
        Block block = server.getWorlds().getFirst().getBlockAt(x, y, z);
        block.setType(material);
        return block;
    }
}
