package dev.nandi0813.practice.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.nandi0813.practice.ZonePractice;
import dev.nandi0813.practice.manager.backend.ConfigManager;
import dev.nandi0813.practice.manager.server.ServerManager;
import dev.nandi0813.practice.testkit.PluginTestBase;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.event.Event;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

final class GoldenHeadTest extends PluginTestBase {

    private static final String TEXTURE = "MATCH-SETTINGS.GOLDEN-HEAD.TEXTURE";
    private static final String TEST_TEXTURE = "https://textures.minecraft.net/texture/golden-head-test";

    private Object originalTexture;
    private PlayerMock player;
    private Location free;

    @BeforeEach
    void setUp() {
        originalTexture = ConfigManager.getConfig().get(TEXTURE);
        player = join("GoldenHeadA");
        free = new Location(player.getWorld(), 500, 100, 500);
    }

    @AfterEach
    void tearDown() {
        ConfigManager.getConfig().set(TEXTURE, originalTexture);
        ServerManager.getInstance().getGoldenHead().reload();
        free.getBlock().setType(Material.AIR);
        quit(player);
    }

    @Test
    void texturedGoldenHeadIsNotABlock() {
        ConfigManager.getConfig().set(TEXTURE, TEST_TEXTURE);
        ServerManager.getInstance().getGoldenHead().reload();
        ItemStack item = ServerManager.getInstance().getGoldenHead().getItem();

        // MockBukkit's ItemStack copy drops data components, so ITEM_MODEL/PROFILE are checked on a live server.
        assertFalse(item.getType().isBlock(), "textured golden head is not a block item");
        assertEquals(Material.GOLDEN_APPLE, item.getType(), "textured golden head is a golden apple");
        assertTrue(ServerManager.getInstance().getGoldenHead().isGoldenHead(item), "golden head is recognized");
    }

    @Test
    void legacyGoldenHeadCannotBePlaced() {
        ItemStack legacy = new ItemStack(Material.PLAYER_HEAD);
        legacy.editMeta(m -> m.getPersistentDataContainer()
                .set(new NamespacedKey(ZonePractice.getInstance(), "golden_head_item"), PersistentDataType.BYTE, (byte)
                        1));

        Block block = free.getBlock();
        BlockPlaceEvent event = new BlockPlaceEvent(
                block, block.getState(), block.getRelative(BlockFace.DOWN), legacy, player, true, EquipmentSlot.HAND);
        ServerManager.getInstance().getGoldenHead().onGoldenHeadPlace(event);
        assertTrue(event.isCancelled(), "legacy golden head placement cancelled");
        assertFalse(event.canBuild(), "legacy golden head cannot build");
    }

    @Test
    void legacyGoldenHeadIsUpgradedOnRightClick() {
        ConfigManager.getConfig().set(TEXTURE, TEST_TEXTURE);
        ServerManager.getInstance().getGoldenHead().reload();

        ItemStack legacy = new ItemStack(Material.PLAYER_HEAD, 3);
        legacy.editMeta(m -> m.getPersistentDataContainer()
                .set(new NamespacedKey(ZonePractice.getInstance(), "golden_head_item"), PersistentDataType.BYTE, (byte)
                        1));
        player.getInventory().setItemInMainHand(legacy);

        PlayerInteractEvent event = new PlayerInteractEvent(
                player, Action.RIGHT_CLICK_AIR, legacy, null, BlockFace.SELF, EquipmentSlot.HAND);
        ServerManager.getInstance().getGoldenHead().onGoldenHeadInteract(event);

        ItemStack now = player.getInventory().getItemInMainHand();
        assertEquals(Material.GOLDEN_APPLE, now.getType(), "legacy golden head replaced by the current item");
        assertEquals(3, now.getAmount(), "amount preserved");
        assertTrue(ServerManager.getInstance().getGoldenHead().isGoldenHead(now), "upgraded stack is a golden head");
        assertTrue(event.useItemInHand() == Event.Result.DENY, "right click does not eat the legacy head");
    }

    @Test
    void plainPlayerHeadIsNotCancelledByGoldenHead() {
        Block block = free.getBlock();
        BlockPlaceEvent event = new BlockPlaceEvent(
                block,
                block.getState(),
                block.getRelative(BlockFace.DOWN),
                new ItemStack(Material.PLAYER_HEAD),
                player,
                true,
                EquipmentSlot.HAND);
        ServerManager.getInstance().getGoldenHead().onGoldenHeadPlace(event);
        assertFalse(event.isCancelled(), "plain player head is not treated as a golden head");
    }
}
