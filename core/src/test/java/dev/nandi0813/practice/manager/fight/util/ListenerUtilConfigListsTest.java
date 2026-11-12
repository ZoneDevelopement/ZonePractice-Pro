package dev.nandi0813.practice.manager.fight.util;

import static dev.nandi0813.practice.util.PermanentConfig.PLACED_IN_FIGHT;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.nandi0813.practice.manager.backend.ConfigManager;
import dev.nandi0813.practice.manager.ladder.enums.ItemPickupMode;
import dev.nandi0813.practice.testkit.PluginTestBase;
import java.util.List;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

final class ListenerUtilConfigListsTest extends PluginTestBase {

    @AfterEach
    void resetLists() {
        ConfigManager.getConfig().set("MATCH-SETTINGS.ITEM-PICKUP-WHITELIST", List.of());
        ConfigManager.getConfig().set("ARENA.PROTECTED-BLOCKS", List.of());
    }

    @Test
    void pickupAllowedWhenModeIsEnabled() {
        assertTrue(ListenerUtil.isPickupAllowed(ItemPickupMode.ENABLED, Material.STONE, () -> false));
    }

    @Test
    void pickupDeniedWhenModeIsDisabledEvenWhitelistedOrDropped() {
        ConfigManager.getConfig().set("MATCH-SETTINGS.ITEM-PICKUP-WHITELIST", List.of("DIAMOND_SWORD"));

        assertFalse(ListenerUtil.isPickupAllowed(ItemPickupMode.DISABLED, Material.DIAMOND_SWORD, () -> true));
    }

    @Test
    void playerDroppedItemCanBePickedUpInPlayerDropsMode() {
        assertTrue(ListenerUtil.isPickupAllowed(ItemPickupMode.PLAYER_DROPS, Material.DIAMOND_SWORD, () -> true));
    }

    @Test
    void naturalDropStaysUnpickableInPlayerDropsMode() {
        assertFalse(ListenerUtil.isPickupAllowed(ItemPickupMode.PLAYER_DROPS, Material.STONE, () -> false));
    }

    @Test
    void whitelistedMaterialCanBePickedUpInWhitelistMode() {
        ConfigManager.getConfig().set("MATCH-SETTINGS.ITEM-PICKUP-WHITELIST", List.of("DIAMOND_SWORD"));

        assertTrue(ListenerUtil.isPickupAllowed(ItemPickupMode.WHITELIST, Material.DIAMOND_SWORD, () -> false));
        assertFalse(ListenerUtil.isPickupAllowed(ItemPickupMode.WHITELIST, Material.STONE, () -> false));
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
