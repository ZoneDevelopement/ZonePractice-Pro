package dev.nandi0813.practice.manager.arena.util;

import com.sk89q.worldedit.EditSession;
import com.sk89q.worldedit.WorldEdit;
import com.sk89q.worldedit.bukkit.BukkitAdapter;
import com.sk89q.worldedit.function.operation.ForwardExtentCopy;
import com.sk89q.worldedit.function.operation.Operations;
import com.sk89q.worldedit.regions.CuboidRegion;
import com.sk89q.worldedit.regions.Region;
import com.sk89q.worldedit.world.block.BlockTypes;
import dev.nandi0813.practice.ZonePractice;
import dev.nandi0813.practice.util.Common;
import dev.nandi0813.practice.util.Cuboid;
import java.util.function.Consumer;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.jetbrains.annotations.Nullable;

public enum FaweUtil {
    ;

    public static void deleteFAWE(final Cuboid cuboid) {
        try (EditSession editSession = WorldEdit.getInstance()
                .newEditSessionBuilder()
                .world(BukkitAdapter.adapt(cuboid.getWorld()))
                .fastMode(true)
                .build()) {
            editSession.setBlocks(
                    (Region) new CuboidRegion(
                            BukkitAdapter.adapt(cuboid.getLowerNE()).toBlockPoint(),
                            BukkitAdapter.adapt(cuboid.getUpperSW()).toBlockPoint()),
                    BlockTypes.AIR);
            editSession.flushQueue();
        } catch (Exception e) {
            Common.sendConsoleMMMessage("<red>Error during delete operation: " + e.getMessage());
        }
    }

    public static void deleteFAWEAsync(final Cuboid cuboid, @Nullable final Runnable onComplete) {
        if (!ZonePractice.getInstance().isEnabled()) {
            deleteFAWE(cuboid);
            if (onComplete != null) onComplete.run();
            return;
        }

        Bukkit.getScheduler().runTaskAsynchronously(ZonePractice.getInstance(), () -> {
            deleteFAWE(cuboid);
            if (!ZonePractice.getInstance().isEnabled()) return;
            if (onComplete != null) {
                Bukkit.getScheduler().runTask(ZonePractice.getInstance(), onComplete);
            }
        });
    }

    public static boolean copyFAWEWithResult(
            final Cuboid copyFrom, final Location reference, final Location newLocation) {
        int targetX = copyFrom.getLowerX() - reference.getBlockX() + newLocation.getBlockX();
        int targetY = copyFrom.getLowerY() - reference.getBlockY() + newLocation.getBlockY();
        int targetZ = copyFrom.getLowerZ() - reference.getBlockZ() + newLocation.getBlockZ();
        Location destination = new Location(newLocation.getWorld(), targetX, targetY, targetZ);

        try (EditSession editSession = WorldEdit.getInstance()
                .newEditSessionBuilder()
                .world(BukkitAdapter.adapt(newLocation.getWorld()))
                .fastMode(true)
                .build()) {
            ForwardExtentCopy forwardExtentCopy = new ForwardExtentCopy(
                    BukkitAdapter.adapt(copyFrom.getWorld()),
                    new CuboidRegion(
                            BukkitAdapter.adapt(copyFrom.getLowerNE()).toBlockPoint(),
                            BukkitAdapter.adapt(copyFrom.getUpperSW()).toBlockPoint()),
                    editSession,
                    BukkitAdapter.adapt(destination).toBlockPoint());

            forwardExtentCopy.setCopyingEntities(false);
            forwardExtentCopy.setCopyingBiomes(true);

            Operations.complete(forwardExtentCopy);
            editSession.flushQueue();
            return true;

        } catch (Exception e) {
            Common.sendConsoleMMMessage("<red>" + "Error during copy-paste operation: " + e.getMessage());
            return false;
        }
    }

    public static void copyFAWEAsync(
            final Cuboid copyFrom,
            final Location reference,
            final Location newLocation,
            @Nullable final Consumer<Boolean> onComplete) {
        if (!ZonePractice.getInstance().isEnabled()) {
            boolean success = copyFAWEWithResult(copyFrom, reference, newLocation);
            if (onComplete != null) onComplete.accept(success);
            return;
        }

        Bukkit.getScheduler().runTaskAsynchronously(ZonePractice.getInstance(), () -> {
            boolean success = copyFAWEWithResult(copyFrom, reference, newLocation);
            if (!ZonePractice.getInstance().isEnabled()) return;
            if (onComplete != null) {
                Bukkit.getScheduler().runTask(ZonePractice.getInstance(), () -> onComplete.accept(success));
            }
        });
    }
}
