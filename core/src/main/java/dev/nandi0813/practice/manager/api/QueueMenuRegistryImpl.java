package dev.nandi0813.practice.manager.api;

import dev.nandi0813.api.Interface.QueueMenuButton;
import dev.nandi0813.api.Interface.QueueMenuRegistry;
import dev.nandi0813.practice.ZonePractice;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.logging.Level;
import lombok.Getter;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;

public class QueueMenuRegistryImpl implements QueueMenuRegistry {

    private static final int MAX_SLOT = 53;
    private static final QueueMenuRegistryImpl INSTANCE = new QueueMenuRegistryImpl();

    public static QueueMenuRegistryImpl getInstance() {
        return INSTANCE;
    }

    private record Entry(Plugin owner, QueueMenuButton button) {}

    private final Map<String, Entry> entries = new LinkedHashMap<>();
    private final Set<String> slotWarned = new HashSet<>();

    /** Changes with every registration, so a menu knows when to rebuild. */
    @Getter
    private int version;

    private QueueMenuRegistryImpl() {}

    @Override
    public void register(Plugin owner, QueueMenuButton button) {
        Objects.requireNonNull(owner, "owner");
        Objects.requireNonNull(button, "button");
        String id = button.getId();
        RegistryIds.validate(id);
        if (button.getSlot() < 0 || button.getSlot() > MAX_SLOT) {
            throw new IllegalArgumentException("Slot of queue menu button '" + id + "' must be 0-" + MAX_SLOT);
        }
        if (entries.putIfAbsent(id, new Entry(owner, button)) != null) {
            throw new IllegalArgumentException("Queue menu button '" + id + "' is already registered");
        }
        slotWarned.remove(id);
        version++;
    }

    @Override
    public boolean unregister(String id) {
        if (entries.remove(id) == null) return false;
        version++;
        return true;
    }

    @Override
    public void unregisterAll(Plugin owner) {
        if (entries.values().removeIf(entry -> entry.owner().equals(owner))) version++;
    }

    public List<QueueMenuButton> getButtons() {
        return entries.values().stream().map(Entry::button).toList();
    }

    public ItemStack getIcon(QueueMenuButton button, boolean ranked) {
        try {
            return button.getIcon(ranked);
        } catch (Exception e) {
            logFailure(button, "getIcon", e);
            return null;
        }
    }

    /** Does nothing for a button that was unregistered while the menu was open. */
    public void click(QueueMenuButton button, Player player, boolean ranked) {
        Entry entry = entries.get(button.getId());
        if (entry == null || entry.button() != button) return;
        try {
            button.onClick(player, ranked);
        } catch (Exception e) {
            logFailure(button, "onClick", e);
        }
    }

    public void warnSlotTaken(QueueMenuButton button) {
        if (slotWarned.add(button.getId())) {
            ZonePractice.getInstance()
                    .getLogger()
                    .warning("Queue menu button '" + button.getId() + "' is hidden: slot " + button.getSlot()
                            + " is already used or outside the menu.");
        }
    }

    private void logFailure(QueueMenuButton button, String method, Exception e) {
        Entry entry = entries.get(button.getId());
        String owner = entry != null ? entry.owner().getName() : "unknown plugin";
        ZonePractice.getInstance()
                .getLogger()
                .log(
                        Level.WARNING,
                        "Queue menu button '" + button.getId() + "' from " + owner + " failed in " + method,
                        e);
    }
}
