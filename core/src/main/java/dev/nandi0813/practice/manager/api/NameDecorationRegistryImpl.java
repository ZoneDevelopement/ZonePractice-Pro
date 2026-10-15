package dev.nandi0813.practice.manager.api;

import dev.nandi0813.api.Enum.NameLocation;
import dev.nandi0813.api.Interface.NameDecorationRegistry;
import dev.nandi0813.api.Interface.NameDecorator;
import dev.nandi0813.practice.ZonePractice;
import dev.nandi0813.practice.manager.nametag.NametagManager;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import java.util.logging.Level;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.ComponentLike;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

public class NameDecorationRegistryImpl implements NameDecorationRegistry {

    private static final NameDecorationRegistryImpl INSTANCE = new NameDecorationRegistryImpl();

    public static NameDecorationRegistryImpl getInstance() {
        return INSTANCE;
    }

    private record Entry(Plugin owner, NameDecorator decorator, long order) {}

    private final Map<String, Entry> entries = new ConcurrentHashMap<>();
    private final AtomicLong registrationCounter = new AtomicLong();

    private NameDecorationRegistryImpl() {}

    @Override
    public void register(Plugin owner, NameDecorator decorator) {
        Objects.requireNonNull(owner, "owner");
        Objects.requireNonNull(decorator, "decorator");
        String id = decorator.getId();
        RegistryIds.validate(id);

        Entry entry = new Entry(owner, decorator, registrationCounter.getAndIncrement());
        if (entries.putIfAbsent(id, entry) != null) {
            throw new IllegalArgumentException("Name decorator '" + id + "' is already registered");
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
    public List<NameDecorator> getDecorators() {
        return entries.values().stream()
                .sorted(Comparator.comparingInt(
                                (Entry entry) -> entry.decorator().getPriority())
                        .thenComparingLong(Entry::order))
                .map(Entry::decorator)
                .toList();
    }

    @Override
    public void refresh(Player player) {
        NametagManager.getInstance().updateNametag(player);
    }

    public Component getPrefix(Player player, NameLocation location) {
        if (entries.isEmpty()) return Component.empty();

        List<NameDecorator> decorators = getDecorators();
        List<Component> parts = new ArrayList<>();
        for (int i = decorators.size() - 1; i >= 0; i--) {
            NameDecorator decorator = decorators.get(i);
            try {
                Component prefix = decorator.getPrefix(player, location);
                if (prefix != null) parts.add(prefix);
            } catch (Exception e) {
                logFailure(decorator, "getPrefix", e);
            }
        }

        return parts.isEmpty() ? Component.empty() : Component.textOfChildren(parts.toArray(new ComponentLike[0]));
    }

    public Component getSuffix(Player player, NameLocation location) {
        if (entries.isEmpty()) return Component.empty();

        List<Component> parts = new ArrayList<>();
        for (NameDecorator decorator : getDecorators()) {
            try {
                Component suffix = decorator.getSuffix(player, location);
                if (suffix != null) parts.add(suffix);
            } catch (Exception e) {
                logFailure(decorator, "getSuffix", e);
            }
        }

        return parts.isEmpty() ? Component.empty() : Component.textOfChildren(parts.toArray(new ComponentLike[0]));
    }

    public Component decorate(Player player, NameLocation location, Component name) {
        if (entries.isEmpty()) return name;

        return Component.textOfChildren(getPrefix(player, location), name, getSuffix(player, location));
    }

    private void logFailure(NameDecorator decorator, String method, Exception e) {
        Entry entry = entries.get(decorator.getId());
        String owner = entry != null ? entry.owner().getName() : "unknown plugin";
        ZonePractice.getInstance()
                .getLogger()
                .log(
                        Level.WARNING,
                        "Name decorator '" + decorator.getId() + "' from " + owner + " failed in " + method,
                        e);
    }
}
