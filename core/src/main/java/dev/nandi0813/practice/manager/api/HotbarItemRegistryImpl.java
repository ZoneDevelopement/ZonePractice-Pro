package dev.nandi0813.practice.manager.api;

import dev.nandi0813.api.Enum.HotbarLayout;
import dev.nandi0813.api.Interface.HotbarItem;
import dev.nandi0813.api.Interface.HotbarItemRegistry;
import dev.nandi0813.practice.ZonePractice;
import dev.nandi0813.practice.manager.inventory.Inventory;
import dev.nandi0813.practice.manager.inventory.InventoryManager;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import java.util.logging.Level;
import org.bukkit.Bukkit;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;

public class HotbarItemRegistryImpl implements HotbarItemRegistry {

    private static final HotbarItemRegistryImpl INSTANCE = new HotbarItemRegistryImpl();
    private static final int MAX_SLOT = 35;

    public static HotbarItemRegistryImpl getInstance() {
        return INSTANCE;
    }

    private record Entry(Plugin owner, HotbarItem item, long order) {}

    private final Map<String, Entry> entries = new ConcurrentHashMap<>();
    private final Set<String> warnedSlotConflicts = ConcurrentHashMap.newKeySet();
    private final AtomicLong registrationCounter = new AtomicLong();
    private final NamespacedKey itemIdKey = new NamespacedKey(ZonePractice.getInstance(), "zpp-addon-hotbar-item");

    private HotbarItemRegistryImpl() {}

    @Override
    public void register(Plugin owner, HotbarItem item) {
        Objects.requireNonNull(owner, "owner");
        Objects.requireNonNull(item, "item");
        String id = item.getId();
        RegistryIds.validate(id);
        Objects.requireNonNull(item.getLayout(), "layout");

        int slot = item.getSlot();
        if (slot < 0 || slot > MAX_SLOT) {
            throw new IllegalArgumentException("Hotbar item '" + id + "' slot " + slot + " is out of 0-35");
        }

        Entry entry = new Entry(owner, item, registrationCounter.getAndIncrement());
        if (entries.putIfAbsent(id, entry) != null) {
            throw new IllegalArgumentException("Hotbar item '" + id + "' is already registered");
        }
    }

    @Override
    public boolean unregister(String id) {
        if (id == null || entries.remove(id) == null) return false;

        warnedSlotConflicts.remove(id);
        removeFromOnlinePlayers(Set.of(id));
        return true;
    }

    @Override
    public void unregisterAll(Plugin owner) {
        Set<String> removed = new HashSet<>();
        entries.entrySet().removeIf(entry -> {
            if (!entry.getValue().owner().equals(owner)) return false;
            removed.add(entry.getKey());
            return true;
        });
        if (removed.isEmpty()) return;

        warnedSlotConflicts.removeAll(removed);
        removeFromOnlinePlayers(removed);
    }

    @Override
    public void refresh(Player player) {
        removeItems(player, null);

        Inventory inventory = InventoryManager.getInstance().getPlayerInventory(player);
        if (inventory != null) applyItems(player, inventory.getType());

        player.updateInventory();
    }

    @Override
    public String getItemId(ItemStack itemStack) {
        if (itemStack == null || itemStack.getType().isAir() || !itemStack.hasItemMeta()) return null;
        return itemStack.getItemMeta().getPersistentDataContainer().get(itemIdKey, PersistentDataType.STRING);
    }

    public void applyItems(Player player, Inventory.InventoryType inventoryType) {
        HotbarLayout layout = toLayout(inventoryType);
        PlayerInventory playerInventory = player.getInventory();

        for (Entry entry : sortedEntries()) {
            HotbarItem item = entry.item();
            if (item.getLayout() != layout) continue;

            ItemStack itemStack;
            try {
                itemStack = item.getItem(player);
            } catch (Exception e) {
                logFailure(entry, "getItem", e);
                continue;
            }
            if (itemStack == null || itemStack.getType().isAir()) continue;

            ItemStack current = playerInventory.getItem(item.getSlot());
            if (current != null && !current.getType().isAir()) {
                if (warnedSlotConflicts.add(item.getId())) {
                    ZonePractice.getInstance()
                            .getLogger()
                            .warning("Hotbar item '" + item.getId() + "' from "
                                    + entry.owner().getName() + " skipped: slot " + item.getSlot()
                                    + " is already used in layout " + layout);
                }
                continue;
            }

            ItemStack tagged = itemStack.clone();
            tagged.editMeta(
                    meta -> meta.getPersistentDataContainer().set(itemIdKey, PersistentDataType.STRING, item.getId()));
            playerInventory.setItem(item.getSlot(), tagged);
        }
    }

    public boolean handleUse(Player player, ItemStack itemStack) {
        String id = getItemId(itemStack);
        if (id == null) return false;

        Entry entry = entries.get(id);
        if (entry != null) {
            try {
                entry.item().onUse(player);
            } catch (Exception e) {
                logFailure(entry, "onUse", e);
            }
        }
        return true;
    }

    public static HotbarLayout toLayout(Inventory.InventoryType inventoryType) {
        return switch (inventoryType) {
            case LOBBY -> HotbarLayout.LOBBY;
            case MATCH_QUEUE -> HotbarLayout.MATCH_QUEUE;
            case EVENT_QUEUE -> HotbarLayout.EVENT_QUEUE;
            case PARTY -> HotbarLayout.PARTY;
            case SPEC_MODE_LOBBY -> HotbarLayout.SPECTATOR_LOBBY;
            case SPECTATE_MATCH -> HotbarLayout.SPECTATE_MATCH;
            case SPECTATE_EVENT -> HotbarLayout.SPECTATE_EVENT;
            case SPECTATE_FFA -> HotbarLayout.SPECTATE_FFA;
            case STAFF_MODE -> HotbarLayout.STAFF_MODE;
        };
    }

    private List<Entry> sortedEntries() {
        return entries.values().stream()
                .sorted(Comparator.comparingLong(Entry::order))
                .toList();
    }

    private void removeFromOnlinePlayers(Set<String> ids) {
        Runnable task = () -> {
            for (Player player : Bukkit.getOnlinePlayers()) {
                removeItems(player, ids);
            }
        };

        if (Bukkit.isPrimaryThread()) task.run();
        else Bukkit.getScheduler().runTask(ZonePractice.getInstance(), task);
    }

    private void removeItems(Player player, Set<String> ids) {
        PlayerInventory playerInventory = player.getInventory();
        for (int slot = 0; slot <= MAX_SLOT; slot++) {
            String id = getItemId(playerInventory.getItem(slot));
            if (id != null && (ids == null || ids.contains(id))) {
                playerInventory.setItem(slot, null);
            }
        }
    }

    private void logFailure(Entry entry, String method, Exception e) {
        ZonePractice.getInstance()
                .getLogger()
                .log(
                        Level.WARNING,
                        "Hotbar item '" + entry.item().getId() + "' from "
                                + entry.owner().getName() + " failed in " + method,
                        e);
    }
}
