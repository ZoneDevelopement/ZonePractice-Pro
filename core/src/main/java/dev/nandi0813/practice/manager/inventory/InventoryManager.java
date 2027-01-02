package dev.nandi0813.practice.manager.inventory;

import com.github.retrooper.packetevents.PacketEvents;
import com.github.retrooper.packetevents.event.PacketListenerPriority;
import dev.nandi0813.practice.ZonePractice;
import dev.nandi0813.practice.manager.arena.environment.ArenaEnvironment;
import dev.nandi0813.practice.manager.backend.BackendManager;
import dev.nandi0813.practice.manager.backend.ConfigFile;
import dev.nandi0813.practice.manager.backend.ConfigManager;
import dev.nandi0813.practice.manager.fight.match.Match;
import dev.nandi0813.practice.manager.fight.match.MatchManager;
import dev.nandi0813.practice.manager.inventory.inventories.*;
import dev.nandi0813.practice.manager.inventory.inventories.spectate.SpecEventInventory;
import dev.nandi0813.practice.manager.inventory.inventories.spectate.SpecFfaInventory;
import dev.nandi0813.practice.manager.inventory.inventories.spectate.SpecMatchInventory;
import dev.nandi0813.practice.manager.inventory.inventories.spectate.SpecModeLobbyInventory;
import dev.nandi0813.practice.manager.inventory.service.InventoryCosmeticService;
import dev.nandi0813.practice.manager.profile.Profile;
import dev.nandi0813.practice.manager.profile.ProfileManager;
import dev.nandi0813.practice.manager.profile.enums.ProfileStatus;
import dev.nandi0813.practice.manager.server.ServerManager;
import dev.nandi0813.practice.util.ItemSerializationUtil;
import dev.nandi0813.practice.util.playerutil.PlayerUtil;
import java.util.*;
import lombok.Getter;
import org.bukkit.Bukkit;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

@Getter
public class InventoryManager extends ConfigFile {

    private static InventoryManager instance;

    public static InventoryManager getInstance() {
        if (instance == null) instance = new InventoryManager();
        return instance;
    }

    public static final boolean SPECTATOR_MODE_ENABLED = ConfigManager.getBoolean("SPECTATOR-SETTINGS.SPECTATOR-MODE");
    public static final boolean SPECTATOR_MENU_ENABLED = ConfigManager.getBoolean("SPECTATOR-SETTINGS.SPECTATOR-MENU");
    public static final boolean SPECTATOR_MENU_FFA = ConfigManager.getBoolean("SPECTATOR-SETTINGS.SPECTATOR-MENU-FFA");
    public static final boolean SPECTATOR_MENU_EVENTS =
            ConfigManager.getBoolean("SPECTATOR-SETTINGS.SPECTATOR-MENU-EVENTS");
    public static final double STAFF_SPECTATOR_SPEED = ConfigManager.getDouble("STAFF-MODE.STAFF-SPECTATOR-SPEED");

    private final Map<Inventory.InventoryType, Inventory> inventories = new HashMap<>();
    private final List<Player> setupModePlayers = new ArrayList<>();
    private final NamespacedKey lobbyCosmeticItemKey =
            new NamespacedKey(ZonePractice.getInstance(), "zpp-cosmetic-item");
    private final NamespacedKey lobbyCosmeticTypeKey =
            new NamespacedKey(ZonePractice.getInstance(), "zpp-cosmetic-type");
    private final InventoryCosmeticService cosmeticService = new InventoryCosmeticService();

    private InventoryManager() {
        super("", "inventories");

        reloadFile();

        InventoryListener inventoryListener = new InventoryListener();
        Bukkit.getPluginManager().registerEvents(inventoryListener, ZonePractice.getInstance());
        PacketEvents.getAPI().getEventManager().registerListener(inventoryListener, PacketListenerPriority.MONITOR);
    }

    public void loadInventories() {
        this.inventories.put(Inventory.InventoryType.LOBBY, new LobbyInventory());
        this.inventories.put(Inventory.InventoryType.PARTY, new PartyInventory());
        this.inventories.put(Inventory.InventoryType.MATCH_QUEUE, new MatchQueueInventory());
        this.inventories.put(Inventory.InventoryType.EVENT_QUEUE, new EventQueueInventory());
        this.inventories.put(Inventory.InventoryType.STAFF_MODE, new StaffInventory());
        this.inventories.put(Inventory.InventoryType.SPECTATE_EVENT, new SpecEventInventory());
        this.inventories.put(Inventory.InventoryType.SPECTATE_FFA, new SpecFfaInventory());
        this.inventories.put(Inventory.InventoryType.SPECTATE_MATCH, new SpecMatchInventory());
        this.inventories.put(Inventory.InventoryType.SPEC_MODE_LOBBY, new SpecModeLobbyInventory());

        this.getData();
    }

    public Inventory getPlayerInventory(Player player) {
        for (Inventory inventory : this.inventories.values())
            if (inventory.getPlayers().contains(player)) return inventory;
        return null;
    }

    public void setInventory(Player player, Inventory.InventoryType inventoryType) {
        if (inventoryType == null) {
            Inventory playerInv = this.getPlayerInventory(player);
            if (playerInv != null) {
                playerInv.getPlayers().remove(player);
            }
            dev.nandi0813.practice.manager.fight.util.PlayerUtil.clearInventory(player);
            return;
        }

        Inventory inventory = this.inventories.get(inventoryType);
        if (inventory != null) {
            inventory.setInventory(player);
        }
    }

    public void setLobbyInventory(Player player, boolean teleport) {
        setLobbyInventory(player, teleport, null);
    }

    public void setLobbyInventory(Player player, boolean teleport, Match expectedMatch) {
        // The player is already in a (newer) match, a stale cleanup must not reset them.
        Match registered = MatchManager.getInstance().getPlayerMatches().get(player);
        if (registered != null && registered != expectedMatch) return;

        Profile profile = ProfileManager.getInstance().getProfile(player);
        profile.setStatus(ProfileStatus.LOBBY);
        dev.nandi0813.practice.manager.fight.util.PlayerUtil.resetAttackSpeed(player);

        PlayerUtil.clearPlayer(player, false, profile.isFlying(), true);
        ArenaEnvironment.reset(player);

        if (ZonePractice.getInstance().isEnabled()) {
            Bukkit.getScheduler()
                    .runTask(ZonePractice.getInstance(), () -> InventoryUtil.setLobbyNametag(player, profile));
        } else {
            InventoryUtil.setLobbyNametag(player, profile);
        }

        if (teleport) {
            player.closeInventory();
        }

        if (profile.isStaffMode()) {
            setStaffModeInventory(player);
        } else if (profile.isSpectatorMode()) {
            setInventory(player, Inventory.InventoryType.SPEC_MODE_LOBBY);
        } else if (profile.isParty()) {
            setInventory(player, Inventory.InventoryType.PARTY);
        } else {
            setInventory(player, Inventory.InventoryType.LOBBY);
        }

        if (teleport && ServerManager.getLobby() != null) {
            player.teleport(ServerManager.getLobby());
        }

        player.updateInventory();
        applyLobbyCosmetics(player);
    }

    public void setMatchQueueInventory(Player player) {
        setMatchQueueInventory(player, true);
    }

    public void setMatchQueueInventory(Player player, boolean closeInventory) {
        ProfileManager.getInstance().getProfile(player).setStatus(ProfileStatus.QUEUE);

        if (closeInventory) {
            player.closeInventory();
        }

        setInventory(player, Inventory.InventoryType.MATCH_QUEUE);
    }

    public void applyLobbyCosmetics(Player player) {
        cosmeticService.applyLobbyCosmetics(player);
    }

    @SuppressWarnings("BooleanMethodIsAlwaysInverted")
    public boolean shouldRenderLobbyCosmetics(Profile profile) {
        return cosmeticService.shouldRenderLobbyCosmetics(profile);
    }

    public boolean isPlayerSwapEnabled() {
        return cosmeticService.isPlayerSwapEnabled();
    }

    public boolean isLobbyCosmeticItem(org.bukkit.inventory.ItemStack itemStack) {
        return cosmeticService.isLobbyCosmeticItem(itemStack);
    }

    public dev.nandi0813.practice.manager.profile.cosmetics.CosmeticsData.LobbyItemType getLobbyCosmeticType(
            org.bukkit.inventory.ItemStack itemStack) {
        return cosmeticService.getLobbyCosmeticType(itemStack);
    }

    public void setEventQueueInventory(Player player) {
        player.closeInventory();
        setInventory(player, Inventory.InventoryType.EVENT_QUEUE);
    }

    public void setStaffModeInventory(Player player) {
        Profile profile = ProfileManager.getInstance().getProfile(player);
        profile.setStatus(ProfileStatus.STAFF_MODE);
        profile.setStaffMode(true);

        PlayerUtil.clearPlayer(player, false, player.hasPermission("zpp.staffmode.fly"), false);
        setInventory(player, Inventory.InventoryType.STAFF_MODE);
    }

    @Override
    public void setData() {
        for (Inventory inventory : this.inventories.values()) {
            if (inventory.getInvArmor().isNull()) {
                BackendManager.getConfig()
                        .set("INV-ARMORS." + inventory.getType().name().toUpperCase(), null);
            } else {
                BackendManager.getConfig()
                        .set(
                                "INV-ARMORS." + inventory.getType().name().toUpperCase(),
                                ItemSerializationUtil.itemStackArrayToBase64(
                                        inventory.getInvArmor().getArmorContent()));
            }
        }

        BackendManager.save();
    }

    @Override
    public void getData() {
        if (!BackendManager.getConfig().isConfigurationSection("INV-ARMORS")) return;

        for (String key : Objects.requireNonNull(BackendManager.getConfig().getConfigurationSection("INV-ARMORS"))
                .getKeys(false)) {
            Inventory.InventoryType type;
            try {
                type = Inventory.InventoryType.valueOf(key);
            } catch (IllegalArgumentException e) {
                continue;
            }

            Inventory inventory = this.inventories.get(type);
            if (inventory == null) continue;

            ItemStack[] armorContent;
            try {
                armorContent = ItemSerializationUtil.itemStackArrayFromBase64(
                        BackendManager.getConfig().getString("INV-ARMORS." + key));
            } catch (Exception e) {
                continue;
            }
            if (armorContent == null) continue;

            inventory.getInvArmor().setArmorContent(armorContent);
        }
    }
}
