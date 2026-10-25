package dev.nandi0813.practice.manager.fight.event;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

import dev.nandi0813.practice.manager.profile.ProfileManager;
import dev.nandi0813.practice.testkit.Blocks;
import dev.nandi0813.practice.testkit.PluginTestBase;
import java.io.File;
import java.lang.reflect.Field;
import java.nio.file.Files;
import java.util.Map;
import java.util.UUID;
import org.bukkit.Material;
import org.bukkit.entity.Item;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

final class EventListenerProfileTest extends PluginTestBase {

    @Test
    void listenersIgnorePlayersWithoutProfile() throws Exception {
        PlayerMock p = join("Erin");
        assertNotNull(ProfileManager.getInstance().getProfile(p));
        removeProfile(p.getUniqueId());
        assertNull(ProfileManager.getInstance().getProfile(p), "profile still loads");

        Item item = p.getWorld().dropItem(p.getLocation(), new ItemStack(Material.STONE));
        assertDoesNotThrow(
                () -> Blocks.place(p, Material.STONE, p.getLocation().clone().add(0, 5, 0)));
        assertDoesNotThrow(
                () -> Blocks.breakBlock(p, p.getLocation().clone().add(0, 5, 0).getBlock()));
        assertDoesNotThrow(() -> server.getPluginManager().callEvent(new PlayerDropItemEvent(p, item)));
    }

    // getProfile reloads from profiles/<uuid>.yml, so the file has to go too
    @SuppressWarnings("unchecked")
    private static void removeProfile(UUID uuid) throws Exception {
        Field profiles = ProfileManager.class.getDeclaredField("profiles");
        profiles.setAccessible(true);
        ((Map<UUID, ?>) profiles.get(ProfileManager.getInstance())).remove(uuid);
        Files.deleteIfExists(
                new File(plugin.getDataFolder(), "profiles/" + uuid.toString().toLowerCase() + ".yml").toPath());
    }
}
