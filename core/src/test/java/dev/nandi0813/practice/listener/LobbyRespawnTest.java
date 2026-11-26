package dev.nandi0813.practice.listener;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import dev.nandi0813.practice.manager.backend.ConfigManager;
import dev.nandi0813.practice.manager.profile.Profile;
import dev.nandi0813.practice.manager.profile.ProfileManager;
import dev.nandi0813.practice.manager.profile.enums.ProfileStatus;
import dev.nandi0813.practice.manager.server.ServerManager;
import dev.nandi0813.practice.testkit.PluginTestBase;
import java.lang.reflect.Field;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.event.player.PlayerRespawnEvent;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

final class LobbyRespawnTest extends PluginTestBase {

    private static final String OPTION = "PLAYER.LOBBY-INVENTORY-ON-RESPAWN";

    private Location originalLobby;
    private Object originalOption;
    private PlayerMock player;

    @BeforeEach
    void setUp() throws ReflectiveOperationException {
        originalLobby = ServerManager.getLobby();
        originalOption = ConfigManager.getConfig().get(OPTION);
        player = join("RespawnTest");
        setLobby(new Location(player.getWorld(), 0, 64, 0));
        Profile profile = ProfileManager.getInstance().getProfile(player);
        profile.setStatus(ProfileStatus.LOBBY);
        player.getInventory().clear();
    }

    @AfterEach
    void tearDown() throws ReflectiveOperationException {
        ConfigManager.getConfig().set(OPTION, originalOption);
        setLobby(originalLobby);
        if (player.isOnline()) quit(player);
    }

    @Test
    void loadsLobbyInventoryWhenEnabled() {
        ConfigManager.getConfig().set(OPTION, true);

        respawnAt(ServerManager.getLobby());

        assertFalse(player.getInventory().isEmpty(), "lobby inventory is given on lobby respawn");
        assertEquals(
                ProfileStatus.LOBBY,
                ProfileManager.getInstance().getProfile(player).getStatus());
    }

    @Test
    void offByDefault() {
        ConfigManager.getConfig().set(OPTION, false);
        ItemStack marker = marker();

        respawnAt(ServerManager.getLobby());

        assertMarkerKept(marker);
    }

    @Test
    void otherWorldIgnored() {
        ConfigManager.getConfig().set(OPTION, true);
        ItemStack marker = marker();
        World other = server.addSimpleWorld("respawn-other");

        respawnAt(new Location(other, 0, 64, 0));

        assertMarkerKept(marker);
    }

    @Test
    void offlineStatusFromAnotherWorldGetsLobbyInventory() {
        ConfigManager.getConfig().set(OPTION, true);
        ProfileManager.getInstance().getProfile(player).setStatus(ProfileStatus.OFFLINE);

        respawnAt(ServerManager.getLobby());

        assertFalse(player.getInventory().isEmpty(), "lobby inventory is given to a player coming from another world");
        assertEquals(
                ProfileStatus.LOBBY,
                ProfileManager.getInstance().getProfile(player).getStatus());
    }

    @Test
    void nonLobbyStatusIgnored() {
        ConfigManager.getConfig().set(OPTION, true);
        ItemStack marker = marker();
        ProfileManager.getInstance().getProfile(player).setStatus(ProfileStatus.FFA);

        respawnAt(ServerManager.getLobby());

        assertMarkerKept(marker);
    }

    private ItemStack marker() {
        ItemStack marker = new ItemStack(Material.DIRT);
        player.getInventory().setItem(0, marker);
        return marker;
    }

    private void assertMarkerKept(ItemStack marker) {
        ItemStack item = player.getInventory().getItem(0);
        assertNotNull(item, "marker item is still in slot 0");
        assertEquals(marker.getType(), item.getType(), "marker item is still in slot 0");
    }

    private void respawnAt(Location location) {
        server.getPluginManager().callEvent(new PlayerRespawnEvent(player, location, false));
        tick(1);
    }

    private static void setLobby(Location location) throws ReflectiveOperationException {
        Field field = ServerManager.class.getDeclaredField("lobby");
        field.setAccessible(true);
        field.set(null, location);
    }
}
