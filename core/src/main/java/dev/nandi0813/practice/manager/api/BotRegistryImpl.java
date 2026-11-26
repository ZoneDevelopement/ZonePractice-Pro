package dev.nandi0813.practice.manager.api;

import dev.nandi0813.api.Interface.BotOptions;
import dev.nandi0813.api.Interface.BotProvider;
import dev.nandi0813.api.Interface.BotRegistry;
import dev.nandi0813.api.Interface.BotSetup;
import dev.nandi0813.practice.ZonePractice;
import dev.nandi0813.practice.manager.backend.LanguageManager;
import dev.nandi0813.practice.manager.bot.BotIdentity;
import dev.nandi0813.practice.manager.bot.BotManager;
import dev.nandi0813.practice.manager.bot.BotPracticeResult;
import dev.nandi0813.practice.util.Common;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.regex.Pattern;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

public final class BotRegistryImpl implements BotRegistry {

    private static final BotRegistryImpl INSTANCE = new BotRegistryImpl();
    private static final Pattern ID_PATTERN = Pattern.compile("[a-z0-9-]{1,32}");

    public static BotRegistryImpl getInstance() {
        return INSTANCE;
    }

    private Plugin owner;
    private BotProvider provider;
    private final Map<UUID, Reservation> reserved = new HashMap<>();

    private record Reservation(Plugin owner, BotIdentity.Token token) {}

    private BotRegistryImpl() {}

    @Override
    public void register(Plugin owner, BotProvider provider) {
        BotIdentity.requireMainThread();
        Objects.requireNonNull(owner, "owner");
        Objects.requireNonNull(provider, "provider");
        String id = provider.getId();
        if (id == null || !ID_PATTERN.matcher(id).matches()) {
            throw new IllegalArgumentException(
                    "Invalid bot provider id '" + id + "': use lowercase [a-z0-9-], 1-32 characters");
        }
        if (this.provider != null)
            throw new IllegalStateException("A bot provider is already registered: " + this.provider.getId());
        this.owner = owner;
        this.provider = provider;
    }

    @Override
    public boolean unregister(BotProvider provider) {
        BotIdentity.requireMainThread();
        if (provider == null || provider != this.provider) return false;
        closeMatches();
        this.provider = null;
        this.owner = null;
        return true;
    }

    @Override
    public void unregisterAll(Plugin owner) {
        BotIdentity.requireMainThread();
        if (owner == null) return;
        if (owner.equals(this.owner)) unregister(this.provider);
        reserved.values().removeIf(reservation -> {
            if (!reservation.owner().equals(owner)) return false;
            BotIdentity.release(reservation.token());
            return true;
        });
    }

    private void closeMatches() {
        BotManager manager = manager();
        if (manager != null) manager.closeAll(BotPracticeResult.Reason.PROVIDER_LOSS);
    }

    @Override
    public BotProvider getProvider() {
        BotIdentity.requireMainThread();
        return provider;
    }

    @Override
    public boolean isAvailable() {
        BotIdentity.requireMainThread();
        BotManager manager = manager();
        return manager != null && manager.isAvailable();
    }

    @Override
    public void openSetup(Player player, BotOptions options) {
        BotIdentity.requireMainThread();
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(options, "options");
        BotManager manager = manager();
        if (manager == null) {
            Common.sendMMMessage(player, LanguageManager.getString("BOT-PRACTICE.UNAVAILABLE"));
            return;
        }
        manager.openSetup(player, options);
    }

    @Override
    public String start(Player player, BotSetup setup) {
        BotIdentity.requireMainThread();
        if (player == null || setup == null) return "INVALID-SETUP";
        BotManager manager = manager();
        if (manager == null) {
            Common.sendMMMessage(player, LanguageManager.getString("BOT-PRACTICE.UNAVAILABLE"));
            return "UNAVAILABLE";
        }
        return manager.startSetup(player, setup);
    }

    @Override
    public BotSetup getLastSetup(Player player) {
        BotIdentity.requireMainThread();
        BotManager manager = manager();
        return player == null || manager == null ? null : manager.getLastSetup(player.getUniqueId());
    }

    @Override
    public UUID reserveEntityId(Plugin owner) {
        BotIdentity.requireMainThread();
        Objects.requireNonNull(owner, "owner");
        UUID id = UUID.randomUUID();
        BotIdentity.Token token = BotIdentity.reserve(UUID.randomUUID(), id, 1L);
        reserved.put(id, new Reservation(owner, token));
        return id;
    }

    @Override
    public void releaseEntityId(UUID entityId) {
        BotIdentity.requireMainThread();
        Reservation reservation = entityId == null ? null : reserved.remove(entityId);
        if (reservation != null) BotIdentity.release(reservation.token());
    }

    @Override
    public boolean isBot(UUID entityId) {
        return BotIdentity.isManaged(entityId);
    }

    private static BotManager manager() {
        ZonePractice plugin = ZonePractice.getInstance();
        return plugin == null ? null : plugin.getBotManager();
    }
}
