package dev.nandi0813.practice.manager.fight.border;

import dev.nandi0813.practice.manager.backend.ConfigManager;
import dev.nandi0813.practice.manager.backend.LanguageManager;
import dev.nandi0813.practice.util.Common;
import dev.nandi0813.practice.util.Cuboid;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Set;
import java.util.UUID;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.WorldBorder;
import org.bukkit.damage.DamageSource;
import org.bukkit.damage.DamageType;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.Nullable;

public class ShrinkingBorder {

    private final BorderHost host;
    private final BorderSettings settings;
    private final WorldBorder worldBorder;
    private final World world;
    private final double centerX;
    private final double centerZ;
    private final double startSize;
    private final double finalSize;
    private final Set<UUID> viewers = new HashSet<>();
    private int elapsed = 0;
    private int shrinkStartedAt = -1;
    private boolean stopped = false;

    private ShrinkingBorder(BorderHost host, BorderSettings settings, Cuboid area) {
        this.host = host;
        this.settings = new BorderSettings(settings);
        this.world = area.getWorld();
        this.centerX = (area.getLowerX() + area.getUpperX() + 1) / 2.0;
        this.centerZ = (area.getLowerZ() + area.getUpperZ() + 1) / 2.0;
        this.startSize = Math.max(area.getSizeX(), area.getSizeZ());
        this.finalSize = Math.min(this.settings.getFinalSize(), this.startSize);
        this.worldBorder = Bukkit.createWorldBorder();
        this.worldBorder.setCenter(centerX, centerZ);
        this.worldBorder.setSize(startSize);
        this.worldBorder.setWarningDistance(Math.max(0, ConfigManager.getInt("SHRINKING-BORDER.WARNING-DISTANCE", 5)));
    }

    /** Returns null when the border is disabled globally, for these settings, or the host has no area. */
    public static @Nullable ShrinkingBorder create(BorderHost host, @Nullable BorderSettings settings) {
        if (!BorderSettings.isGloballyEnabled() || settings == null || !settings.isEnabled()) return null;
        Cuboid area = host.getBorderArea();
        if (area == null) return null;
        ShrinkingBorder border = new ShrinkingBorder(host, settings, area);
        border.syncViewers();
        return border;
    }

    /** Call once per second on the main thread while the fight is live. */
    public void tick() {
        if (stopped) return;
        elapsed++;
        syncViewers();

        int startDelay = settings.getStartDelay();
        int announceBefore = ConfigManager.getInt("SHRINKING-BORDER.ANNOUNCE-BEFORE", 10);
        if (shrinkStartedAt < 0 && announceBefore > 0 && startDelay - elapsed == announceBefore) {
            sendToViewers(LanguageManager.getString("FIGHT.SHRINKING-BORDER.STARTING-SOON")
                    .replace("%seconds%", String.valueOf(announceBefore)));
        }

        if (shrinkStartedAt < 0 && elapsed >= startDelay) {
            shrinkStartedAt = elapsed;
            syncViewers(); // Shows the border to every viewer and starts the shrink.
            sendToViewers(LanguageManager.getString("FIGHT.SHRINKING-BORDER.STARTED"));
        }

        if (shrinkStartedAt < 0) return;
        if ((elapsed - shrinkStartedAt) % settings.getDamageInterval() != 0) return;

        double half = getCurrentSize() / 2.0;
        DamageSource source = DamageSource.builder(DamageType.OUTSIDE_BORDER).build();
        for (Player player : new ArrayList<>(host.getBorderTargets())) {
            if (player == null || !player.isOnline() || player.isDead()) continue;
            Location location = player.getLocation();
            if (!world.equals(location.getWorld())) continue;
            if (Math.abs(location.getX() - centerX) > half || Math.abs(location.getZ() - centerZ) > half) {
                player.damage(settings.getDamage(), source);
            }
        }
    }

    public double getCurrentSize() {
        if (shrinkStartedAt < 0) return startSize;
        double progress = Math.min(1.0, (double) (elapsed - shrinkStartedAt) / settings.getShrinkDuration());
        return startSize - (startSize - finalSize) * progress;
    }

    /** Restores the real world border for every viewer. Safe to call more than once. */
    public void stop() {
        if (stopped) return;
        stopped = true;
        for (UUID uuid : viewers) resetViewer(uuid);
        viewers.clear();
    }

    private void syncViewers() {
        if (shrinkStartedAt < 0) return; // The border stays hidden until it starts shrinking.

        Set<UUID> current = new HashSet<>();
        boolean added = false;
        for (Player player : host.getBorderViewers()) {
            if (player == null || !player.isOnline()) continue;
            UUID uuid = player.getUniqueId();
            current.add(uuid);
            if (viewers.add(uuid)) {
                player.setWorldBorder(worldBorder);
                added = true;
            }
        }

        Iterator<UUID> iterator = viewers.iterator();
        while (iterator.hasNext()) {
            UUID uuid = iterator.next();
            if (current.contains(uuid)) continue;
            iterator.remove();
            resetViewer(uuid);
        }

        // Late viewers get the remaining shrink instead of a restart.
        if (added && shrinkStartedAt >= 0) {
            worldBorder.setSize(getCurrentSize());
            long remainingTicks = Math.max(0, settings.getShrinkDuration() - (elapsed - shrinkStartedAt)) * 20L;
            if (remainingTicks > 0) worldBorder.changeSize(finalSize, remainingTicks);
        }
    }

    private void sendToViewers(String message) {
        for (Player player : host.getBorderViewers()) {
            if (player != null && player.isOnline()) Common.sendMMMessage(player, message);
        }
    }

    private static void resetViewer(UUID uuid) {
        Player player = Bukkit.getPlayer(uuid);
        if (player != null && player.isOnline()) player.setWorldBorder(null);
    }
}
