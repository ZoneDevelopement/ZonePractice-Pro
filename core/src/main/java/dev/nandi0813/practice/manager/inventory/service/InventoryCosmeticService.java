package dev.nandi0813.practice.manager.inventory.service;

import dev.nandi0813.practice.manager.backend.ConfigManager;
import dev.nandi0813.practice.manager.inventory.InventoryManager;
import dev.nandi0813.practice.manager.profile.Profile;
import dev.nandi0813.practice.manager.profile.cosmetics.CosmeticsData;
import dev.nandi0813.practice.manager.profile.cosmetics.CosmeticsPermissionManager;
import dev.nandi0813.practice.manager.profile.enums.ProfileStatus;
import dev.nandi0813.practice.util.Common;
import io.papermc.paper.datacomponent.DataComponentTypes;
import java.util.Locale;
import org.bukkit.Material;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

public final class InventoryCosmeticService {

    public void applyLobbyCosmetics(Player player) {
        if (player == null || !player.isOnline()) {
            return;
        }

        Profile profile = dev.nandi0813.practice.manager.profile.ProfileManager.getInstance()
                .getProfile(player);
        if (profile == null || profile.getCosmeticsData() == null) {
            clearLobbyCosmeticItems(player);
            return;
        }

        if (shouldRenderLobbyCosmetics(profile)) {
            clearLobbyCosmeticItems(player);

            CosmeticsData.LobbyItemType type = profile.getCosmeticsData().getLobbyItemType();
            if (type == null
                    || type == CosmeticsData.LobbyItemType.NONE
                    || !CosmeticsPermissionManager.hasLobbyItemPermission(player, type)) {
                return;
            }

            if (type == CosmeticsData.LobbyItemType.ELYTRA || type == CosmeticsData.LobbyItemType.WIND_CHARGE) {
                player.getInventory().setChestplate(createLobbyElytra());
            }

            if (type == CosmeticsData.LobbyItemType.ELYTRA) {
                placeLobbyCosmeticItem(player, profile, createLobbyRockets(), "ROCKETS");
            } else {
                placeLobbyCosmeticItem(player, profile, createLobbyMovementItem(type), type.name());
            }
            return;
        }

        clearLobbyCosmeticItems(player);
    }

    public boolean shouldRenderLobbyCosmetics(Profile profile) {
        if (profile == null) {
            return false;
        }

        ProfileStatus status = profile.getStatus();
        return status == ProfileStatus.LOBBY || status == ProfileStatus.QUEUE;
    }

    public boolean isLobbyCosmeticItem(ItemStack itemStack) {
        if (itemStack == null || itemStack.getType().isAir() || !itemStack.hasItemMeta()) {
            return false;
        }

        ItemMeta meta = itemStack.getItemMeta();
        return meta.getPersistentDataContainer()
                .has(InventoryManager.getInstance().getLobbyCosmeticItemKey(), PersistentDataType.BYTE);
    }

    public CosmeticsData.LobbyItemType getLobbyCosmeticType(ItemStack itemStack) {
        if (!isLobbyCosmeticItem(itemStack)) {
            return CosmeticsData.LobbyItemType.NONE;
        }

        ItemMeta meta = itemStack.getItemMeta();
        String typeName = meta.getPersistentDataContainer()
                .get(InventoryManager.getInstance().getLobbyCosmeticTypeKey(), PersistentDataType.STRING);
        if (typeName == null || typeName.isBlank()) {
            return CosmeticsData.LobbyItemType.NONE;
        }

        try {
            return CosmeticsData.LobbyItemType.valueOf(typeName.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ignored) {
            return CosmeticsData.LobbyItemType.NONE;
        }
    }

    private void clearLobbyCosmeticItems(Player player) {
        PlayerInventory inventory = player.getInventory();

        if (isLobbyCosmeticItem(inventory.getChestplate())) {
            inventory.setChestplate(null);
        }

        if (isLobbyCosmeticItem(inventory.getItemInOffHand())) {
            inventory.setItemInOffHand(null);
        }

        for (int i = 0; i < inventory.getSize(); i++) {
            ItemStack content = inventory.getItem(i);
            if (isLobbyCosmeticItem(content)) {
                inventory.setItem(i, null);
            }
        }
    }

    public boolean isPlayerSwapEnabled() {
        return ConfigManager.getBoolean("PLAYER.LOBBY-COSMETICS.PLAYER-SWAP", false);
    }

    private void placeLobbyCosmeticItem(Player player, Profile profile, ItemStack item, String slotKey) {
        String configured = ConfigManager.getConfig().getString("PLAYER.LOBBY-COSMETICS.SLOTS." + slotKey, "OFF_HAND");
        boolean configuredOffHand = configured.trim().equalsIgnoreCase("OFF_HAND");
        Boolean override = isPlayerSwapEnabled() ? profile.getCosmeticsData().getLobbyItemInOffHand() : null;
        boolean offHand = override != null ? override : configuredOffHand;

        PlayerInventory inv = player.getInventory();
        if (offHand) {
            ItemStack current = inv.getItemInOffHand();
            if (!current.getType().isAir()) {
                int firstEmpty = inv.firstEmpty();
                if (firstEmpty == -1) {
                    return;
                }
                inv.setItem(firstEmpty, current);
            }
            inv.setItemInOffHand(item);
            return;
        }

        int slot = configuredOffHand ? -1 : parseHotbarSlot(configured);
        if (slot == -1 || !isEmpty(inv.getItem(slot))) {
            slot = firstEmptyHotbarSlot(inv);
        }
        if (slot == -1) {
            slot = inv.firstEmpty();
        }
        if (slot == -1) {
            return;
        }

        inv.setItem(slot, item);
    }

    private static int parseHotbarSlot(String raw) {
        try {
            int slot = Integer.parseInt(raw.trim());
            return slot >= 0 && slot <= 8 ? slot : -1;
        } catch (NumberFormatException e) {
            return -1;
        }
    }

    private static int firstEmptyHotbarSlot(PlayerInventory inv) {
        for (int i = 0; i <= 8; i++) {
            if (isEmpty(inv.getItem(i))) {
                return i;
            }
        }
        return -1;
    }

    private static boolean isEmpty(ItemStack item) {
        return item == null || item.getType().isAir();
    }

    private ItemStack createLobbyRockets() {
        ItemStack rockets = new ItemStack(Material.FIREWORK_ROCKET, 64);
        ItemMeta meta = rockets.getItemMeta();
        if (meta != null) {
            meta.displayName(Common.noItalic(Common.legacyToComponent("<red>Lobby Rockets")));
            tagAsLobbyCosmetic(meta, CosmeticsData.LobbyItemType.NONE);
            rockets.setItemMeta(meta);
        }

        return rockets;
    }

    private ItemStack createLobbyElytra() {
        ItemStack elytra = new ItemStack(Material.ELYTRA);
        ItemMeta meta = elytra.getItemMeta();
        if (meta != null) {
            meta.displayName(Common.noItalic(Common.legacyToComponent("<aqua>Lobby Elytra")));
            meta.addItemFlags(ItemFlag.HIDE_ATTRIBUTES, ItemFlag.HIDE_UNBREAKABLE, ItemFlag.HIDE_ENCHANTS);
            meta.setUnbreakable(true);
            tagAsLobbyCosmetic(meta, CosmeticsData.LobbyItemType.NONE);
            elytra.setItemMeta(meta);
        }

        return elytra;
    }

    private ItemStack createLobbyMovementItem(CosmeticsData.LobbyItemType type) {
        ItemStack itemStack = switch (type) {
            case WIND_CHARGE -> new ItemStack(Material.WIND_CHARGE, 64);
            case TRIDENT -> new ItemStack(Material.TRIDENT, 1);
            case SPEAR -> new ItemStack(Material.NETHERITE_SPEAR, 1);
            case NONE, ELYTRA -> new ItemStack(Material.AIR);
        };

        if (itemStack.getType().isAir()) {
            return itemStack;
        }

        ItemMeta meta = itemStack.getItemMeta();
        if (meta != null) {
            String displayName = switch (type) {
                case WIND_CHARGE -> "<aqua>Wind Charge";
                case TRIDENT -> "<dark_aqua>Riptide Trident";
                case SPEAR -> "<dark_purple>Lunge Spear";
                default -> throw new IllegalStateException("Unexpected value: " + type);
            };

            meta.displayName(Common.noItalic(Common.legacyToComponent(displayName)));
            meta.addItemFlags(ItemFlag.HIDE_ATTRIBUTES, ItemFlag.HIDE_UNBREAKABLE);
            meta.setUnbreakable(true);

            if (type == CosmeticsData.LobbyItemType.TRIDENT) {
                meta.addEnchant(Enchantment.RIPTIDE, 3, true);
            } else if (type == CosmeticsData.LobbyItemType.SPEAR) {
                meta.setEnchantmentGlintOverride(true);
            }

            tagAsLobbyCosmetic(meta, type);
            itemStack.setItemMeta(meta);

            if (type == CosmeticsData.LobbyItemType.SPEAR) {
                itemStack.unsetData(DataComponentTypes.KINETIC_WEAPON);
            }
        }

        return itemStack;
    }

    private void tagAsLobbyCosmetic(ItemMeta meta, CosmeticsData.LobbyItemType type) {
        meta.getPersistentDataContainer()
                .set(InventoryManager.getInstance().getLobbyCosmeticItemKey(), PersistentDataType.BYTE, (byte) 1);
        meta.getPersistentDataContainer()
                .set(InventoryManager.getInstance().getLobbyCosmeticTypeKey(), PersistentDataType.STRING, type.name());
    }
}
