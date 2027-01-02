package dev.nandi0813.practice.manager.inventory;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.nandi0813.practice.manager.fight.event.EventManager;
import dev.nandi0813.practice.manager.fight.event.enums.EventType;
import dev.nandi0813.practice.manager.inventory.Inventory.InventoryType;
import dev.nandi0813.practice.manager.profile.Profile;
import dev.nandi0813.practice.manager.profile.ProfileManager;
import dev.nandi0813.practice.manager.profile.enums.ProfileStatus;
import dev.nandi0813.practice.manager.server.ServerManager;
import dev.nandi0813.practice.manager.spectator.SpectatorManager;
import dev.nandi0813.practice.testkit.Fixtures;
import dev.nandi0813.practice.testkit.PluginTestBase;
import java.lang.reflect.Field;
import java.util.Map;
import java.util.TreeMap;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.BlockFace;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.block.Action;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

final class HotbarTest extends PluginTestBase {

    private static final String LOBBY = "LOBBY-BASIC.NORMAL.";

    private PlayerMock player;

    @BeforeEach
    void setUp() throws ReflectiveOperationException {
        player = join("Hotbar");
        for (String permission : new String[] {
            "zpp.setup", "zpp.staffmode", "zpp.party.joinpublic", "zpp.cosmetics.main", "zpp.admin", "zpp.duel"
        }) player.addAttachment(plugin, permission, false);
        Field lobby = ServerManager.class.getDeclaredField("lobby");
        lobby.setAccessible(true);
        lobby.set(null, new Location(player.getWorld(), 0, 64, 0));
    }

    @AfterEach
    void tearDown() {
        quit(player);
        manager().reloadFile();
        manager().loadInventories();
    }

    @Test
    void lobbyShowsPermissionItemsOnlyWithThePermission() {
        set(LOBBY + "PARTY-JOIN.SLOT", 20);
        set(LOBBY + "STAFF-MODE.SLOT", 21);
        set(LOBBY + "SETUP.SLOT", 22);
        manager().loadInventories();

        assertEquals(
                Map.of(
                        0, Material.WOODEN_SWORD,
                        1, Material.IRON_SWORD,
                        7, Material.NAME_TAG,
                        8, Material.BOOK),
                show(InventoryType.LOBBY));

        for (String permission :
                new String[] {"zpp.setup", "zpp.staffmode", "zpp.party.joinpublic", "zpp.cosmetics.main"}) {
            player.addAttachment(plugin, permission, true);
        }
        assertEquals(
                Map.of(
                        0, Material.WOODEN_SWORD,
                        1, Material.IRON_SWORD,
                        4, Material.NETHER_STAR,
                        7, Material.NAME_TAG,
                        8, Material.BOOK,
                        20, Material.LIME_DYE,
                        21, Material.PINK_DYE,
                        22, Material.REDSTONE),
                show(InventoryType.LOBBY));
    }

    @Test
    void laterItemWinsASharedSlot() {
        player.addAttachment(plugin, "zpp.setup", true);
        player.addAttachment(plugin, "zpp.staffmode", true);
        set(LOBBY + "STAFF-MODE.SLOT", 5);
        set(LOBBY + "SETUP.SLOT", 5);
        extra("LOBBY-BASIC", 0);
        manager().loadInventories();

        Map<Integer, Material> shown = show(InventoryType.LOBBY);
        assertEquals(Material.REDSTONE, shown.get(5), "setup comes after staff mode");
        assertEquals(Material.WOODEN_SWORD, shown.get(0), "normal items come after EXTRA items");
    }

    @Test
    void queueHotbarsShowExtraItems() throws Exception {
        for (String path : new String[] {"QUEUE.MATCH", "QUEUE.EVENT", "PARTY"}) extra(path, 6);
        manager().loadInventories();

        profile().setStatus(ProfileStatus.QUEUE);
        assertEquals(Map.of(4, Material.RED_DYE, 6, Material.DIRT), show(InventoryType.MATCH_QUEUE));
        assertEquals(Map.of(), show(InventoryType.EVENT_QUEUE), "not in an event");
        assertEquals(Material.DIRT, show(InventoryType.PARTY).get(6));

        profile().setStatus(ProfileStatus.LOBBY);
        Fixtures.sumoEvent();
        EventManager.getInstance().startEvent(null, EventType.SUMO);
        tick(2);
        player.addAttachment(plugin, "zpp.event.join", true);
        player.performCommand("event join");
        tick(2);
        assertEquals(Map.of(4, Material.RED_DYE, 6, Material.DIRT), items());
        assertEquals("Leave Sumo Event Queue (Right-Click)", name(4));
    }

    @Test
    void staffHotbarFollowsTheProfile() {
        profile().setStatus(ProfileStatus.STAFF_MODE);
        assertEquals("Hide Myself From Players (Right-Click)", showAndName(InventoryType.STAFF_MODE, 8));
        assertNull(player.getInventory().getItem(7), "not spectating");

        profile().setHideFromPlayers(true);
        SpectatorManager.getInstance().getSpectators().put(player, null);
        assertEquals("Show Myself To Players (Right-Click)", showAndName(InventoryType.STAFF_MODE, 8));
        assertEquals(Material.RED_DYE, items().get(7), "leave spectate item");
        SpectatorManager.getInstance().getSpectators().remove(player);
    }

    @Test
    void matchSpectatorStateIsSetAndTheVisibilityItemFollowsTheProfile() {
        assertEquals("Hide Spectators (Right-Click)", showAndName(InventoryType.SPECTATE_MATCH, 0));
        assertEquals(ProfileStatus.SPECTATE, profile().getStatus());
        assertEquals(0.2f, player.getFlySpeed());
        assertTrue(player.getAllowFlight());

        profile().setHideSpectators(true);
        assertEquals("Show Spectators (Right-Click)", showAndName(InventoryType.SPECTATE_MATCH, 0));
    }

    @Test
    void rightClickRunsTheItem() {
        show(InventoryType.LOBBY);
        messages(player);
        PlayerInteractEvent event = new PlayerInteractEvent(
                player,
                Action.RIGHT_CLICK_AIR,
                player.getInventory().getItem(8),
                null,
                BlockFace.SELF,
                EquipmentSlot.HAND);
        Bukkit.getPluginManager().callEvent(event);
        assertEquals(org.bukkit.event.Event.Result.DENY, event.useItemInHand());
        assertEquals(27, player.getOpenInventory().getTopInventory().getSize(), "kit editor menu");
    }

    @Test
    void onlyThePlayerInventoryItemOpensTheClickedPlayersInventory() {
        PlayerMock target = join("HotbarTarget");
        profile().setStaffMode(true);
        show(InventoryType.STAFF_MODE);

        player.getInventory().setHeldItemSlot(0);
        Bukkit.getPluginManager().callEvent(new PlayerInteractEntityEvent(player, target, EquipmentSlot.HAND));
        assertEquals(5, player.getOpenInventory().getTopInventory().getSize(), "random match item opens nothing");

        player.getInventory().setHeldItemSlot(1);
        Bukkit.getPluginManager().callEvent(new PlayerInteractEntityEvent(player, target, EquipmentSlot.HAND));
        assertTrue(player.getOpenInventory().getTopInventory().getSize() > 5, "player inventory menu");
        quit(target);
    }

    @Test
    void onlyTheUnrankedItemSendsADuelRequest() {
        player.addAttachment(plugin, "zpp.duel", true);
        PlayerMock target = join("HotbarTarget");
        show(InventoryType.LOBBY);

        player.getInventory().setHeldItemSlot(1);
        hit(target);
        assertEquals(5, player.getOpenInventory().getTopInventory().getSize(), "ranked item does nothing");

        player.getInventory().setHeldItemSlot(0);
        hit(target);
        assertEquals(54, player.getOpenInventory().getTopInventory().getSize(), "duel menu");
        quit(target);
    }

    private void hit(Player target) {
        Bukkit.getPluginManager()
                .callEvent(new EntityDamageByEntityEvent(
                        player, target, EntityDamageEvent.DamageCause.ENTITY_ATTACK, 1.0));
    }

    private static InventoryManager manager() {
        return InventoryManager.getInstance();
    }

    private Profile profile() {
        return ProfileManager.getInstance().getProfile(player);
    }

    private static void set(String path, Object value) {
        manager().getConfig().set(path, value);
    }

    private static void extra(String inventoryPath, int slot) {
        YamlConfiguration config = manager().getConfig();
        config.set(inventoryPath + ".EXTRA.TEST.SLOT", slot);
        config.set(inventoryPath + ".EXTRA.TEST.ITEM.NAME", "<red>Extra");
        config.set(inventoryPath + ".EXTRA.TEST.ITEM.MATERIAL", "DIRT");
    }

    private Map<Integer, Material> show(InventoryType type) {
        manager().setInventory(player, type);
        return items();
    }

    private String showAndName(InventoryType type, int slot) {
        manager().setInventory(player, type);
        return name(slot);
    }

    private Map<Integer, Material> items() {
        Map<Integer, Material> items = new TreeMap<>();
        for (int slot = 0; slot < 36; slot++) {
            ItemStack item = player.getInventory().getItem(slot);
            if (item != null && !item.getType().isAir()) items.put(slot, item.getType());
        }
        return items;
    }

    private String name(int slot) {
        return PlainTextComponentSerializer.plainText()
                .serialize(player.getInventory().getItem(slot).getItemMeta().displayName());
    }
}
