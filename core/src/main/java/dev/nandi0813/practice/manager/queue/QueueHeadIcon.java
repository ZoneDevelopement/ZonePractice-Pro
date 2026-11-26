package dev.nandi0813.practice.manager.queue;

import dev.nandi0813.practice.ZonePractice;
import dev.nandi0813.practice.manager.backend.ConfigManager;
import dev.nandi0813.practice.manager.ladder.abstraction.normal.NormalLadder;
import dev.nandi0813.practice.manager.profile.Profile;
import dev.nandi0813.practice.manager.profile.ProfileManager;
import dev.nandi0813.practice.manager.profile.enums.ProfileStatus;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.Display;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.scheduler.BukkitTask;

final class QueueHeadIcon {

    private static final double HEIGHT = 2.5;
    private static final int VIEWER_REFRESH_TICKS = 10;

    private final Queue queue;
    private ItemDisplay display;
    private BukkitTask task;
    private NormalLadder shown;
    private int ticks;

    QueueHeadIcon(Queue queue) {
        this.queue = queue;
    }

    void start() {
        if (display != null || !ConfigManager.getBoolean("QUEUE.HEAD-ICON.ENABLED")) return;

        Player owner = queue.getPlayer();
        if (!owner.isOnline()) return;

        display = owner.getWorld().spawn(location(owner), ItemDisplay.class, entity -> {
            entity.setPersistent(false);
            entity.setVisibleByDefault(false);
            entity.setBillboard(Display.Billboard.VERTICAL);
            entity.setTeleportDuration(3);
        });
        refreshItem();
        refreshViewers();
        task = Bukkit.getScheduler().runTaskTimer(ZonePractice.getInstance(), this::tick, 1L, 1L);
    }

    private void tick() {
        Player owner = queue.getPlayer();
        if (!owner.isOnline() || display == null || !display.isValid()) {
            remove();
            return;
        }

        display.teleport(location(owner));
        refreshItem();
        if (++ticks % VIEWER_REFRESH_TICKS == 0) refreshViewers();
    }

    private void refreshItem() {
        NormalLadder ladder = queue.getCyclingLadder();
        if (ladder == shown) return;

        shown = ladder;
        ItemStack icon = ladder != null ? ladder.getIcon() : null;
        display.setItemStack(icon);
    }

    private void refreshViewers() {
        Player owner = queue.getPlayer();
        for (Player viewer : Bukkit.getOnlinePlayers()) {
            boolean show = viewer.getWorld().equals(owner.getWorld()) && viewer.canSee(owner) && isLobbyViewer(viewer);
            if (show && !viewer.canSee(display)) {
                viewer.showEntity(ZonePractice.getInstance(), display);
            } else if (!show && viewer.canSee(display)) {
                viewer.hideEntity(ZonePractice.getInstance(), display);
            }
        }
    }

    private static boolean isLobbyViewer(Player viewer) {
        Profile profile = ProfileManager.getInstance().getProfile(viewer);
        return profile != null
                && (profile.getStatus() == ProfileStatus.LOBBY || profile.getStatus() == ProfileStatus.QUEUE);
    }

    private static Location location(Player owner) {
        Location at = owner.getLocation().add(0, HEIGHT, 0);
        at.setPitch(0);
        return at;
    }

    void remove() {
        if (task != null) {
            task.cancel();
            task = null;
        }
        if (display != null) {
            // Shown entities stay in each viewer's visibility map until hidden again.
            for (Player viewer : Bukkit.getOnlinePlayers())
                if (viewer.canSee(display)) viewer.hideEntity(ZonePractice.getInstance(), display);
            display.remove();
            display = null;
        }
        shown = null;
        ticks = 0;
    }

    ItemDisplay getDisplay() {
        return display;
    }
}
