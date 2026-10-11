package dev.nandi0813.practice.manager.api;

import dev.nandi0813.api.Interface.CosmeticCategory;
import dev.nandi0813.api.Interface.CosmeticsRegistry;
import dev.nandi0813.practice.ZonePractice;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import java.util.logging.Level;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;

public class CosmeticsRegistryImpl implements CosmeticsRegistry {

    private static final CosmeticsRegistryImpl INSTANCE = new CosmeticsRegistryImpl();

    public static CosmeticsRegistryImpl getInstance() {
        return INSTANCE;
    }

    private record Entry(Plugin owner, CosmeticCategory category, long order) {}

    private final Map<String, Entry> entries = new ConcurrentHashMap<>();
    private final AtomicLong registrationCounter = new AtomicLong();

    private CosmeticsRegistryImpl() {}

    @Override
    public void register(Plugin owner, CosmeticCategory category) {
        Objects.requireNonNull(owner, "owner");
        Objects.requireNonNull(category, "category");
        String id = category.getId();
        RegistryIds.validate(id);

        Entry entry = new Entry(owner, category, registrationCounter.getAndIncrement());
        if (entries.putIfAbsent(id, entry) != null) {
            throw new IllegalArgumentException("Cosmetic category '" + id + "' is already registered");
        }
    }

    @Override
    public boolean unregister(String id) {
        return id != null && entries.remove(id) != null;
    }

    @Override
    public void unregisterAll(Plugin owner) {
        entries.values().removeIf(entry -> entry.owner().equals(owner));
    }

    @Override
    public List<CosmeticCategory> getCategories() {
        return entries.values().stream()
                .sorted(Comparator.comparingInt(
                                (Entry entry) -> entry.category().getPriority())
                        .thenComparingLong(Entry::order))
                .map(Entry::category)
                .toList();
    }

    public ItemStack getIcon(CosmeticCategory category, Player viewer) {
        try {
            return category.getIcon(viewer);
        } catch (Exception e) {
            logFailure(category, "getIcon", e);
            return null;
        }
    }

    public void click(CosmeticCategory category, Player player) {
        try {
            category.onClick(player);
        } catch (Exception e) {
            logFailure(category, "onClick", e);
        }
    }

    private void logFailure(CosmeticCategory category, String method, Exception e) {
        Entry entry = entries.get(category.getId());
        String owner = entry != null ? entry.owner().getName() : "unknown plugin";
        ZonePractice.getInstance()
                .getLogger()
                .log(
                        Level.WARNING,
                        "Cosmetic category '" + category.getId() + "' from " + owner + " failed in " + method,
                        e);
    }
}
