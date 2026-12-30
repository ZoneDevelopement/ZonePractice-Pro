package dev.nandi0813.practice.manager.arena.listener;

import dev.nandi0813.practice.ZonePractice;
import dev.nandi0813.practice.manager.arena.ArenaManager;
import dev.nandi0813.practice.manager.arena.arenas.Arena;
import dev.nandi0813.practice.manager.arena.arenas.ArenaCopy;
import dev.nandi0813.practice.manager.arena.util.ArenaWorldUtil;
import dev.nandi0813.practice.manager.arena.util.BedLocation;
import dev.nandi0813.practice.manager.arena.util.FaweUtil;
import dev.nandi0813.practice.manager.arena.util.PortalLocation;
import dev.nandi0813.practice.manager.backend.LanguageManager;
import dev.nandi0813.practice.manager.fight.util.BlockUtil;
import dev.nandi0813.practice.manager.gui.GUIManager;
import dev.nandi0813.practice.manager.gui.GUIType;
import dev.nandi0813.practice.manager.gui.setup.arena.ArenaGUISetupManager;
import dev.nandi0813.practice.manager.profile.Profile;
import dev.nandi0813.practice.util.*;
import dev.nandi0813.practice.util.actionbar.ActionBar;
import dev.nandi0813.practice.util.actionbar.ActionBarPriority;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.logging.Level;
import lombok.Getter;
import org.bukkit.Bukkit;
import org.bukkit.Chunk;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.BlockState;
import org.bukkit.block.data.BlockData;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockPhysicsEvent;
import org.bukkit.inventory.InventoryHolder;
import org.jetbrains.annotations.Nullable;

public class ArenaCopyUtilListener implements Listener {

    private static final String ACTION_BAR_ID = "arena_copy";

    @Getter
    private static List<Cuboid> copyingCuboids = new ArrayList<>();

    // Reference-counted chunk-based physics blocker (O(1) lookup, safe under concurrent copies/deletes)
    private static final Map<Long, Integer> copyingChunks = new HashMap<>();

    private static long getChunkKey(int chunkX, int chunkZ) {
        return ((long) chunkX << 32) | (chunkZ & 0xFFFFFFFFL);
    }

    private static void addCopyingChunks(Cuboid cuboid) {
        int minChunkX = cuboid.getLowerX() >> 4;
        int maxChunkX = cuboid.getUpperX() >> 4;
        int minChunkZ = cuboid.getLowerZ() >> 4;
        int maxChunkZ = cuboid.getUpperZ() >> 4;

        for (int cx = minChunkX; cx <= maxChunkX; cx++) {
            for (int cz = minChunkZ; cz <= maxChunkZ; cz++) {
                copyingChunks.merge(getChunkKey(cx, cz), 1, Integer::sum);
            }
        }
    }

    private static void removeCopyingChunks(Cuboid cuboid) {
        int minChunkX = cuboid.getLowerX() >> 4;
        int maxChunkX = cuboid.getUpperX() >> 4;
        int minChunkZ = cuboid.getLowerZ() >> 4;
        int maxChunkZ = cuboid.getUpperZ() >> 4;

        for (int cx = minChunkX; cx <= maxChunkX; cx++) {
            for (int cz = minChunkZ; cz <= maxChunkZ; cz++) {
                copyingChunks.computeIfPresent(getChunkKey(cx, cz), (k, count) -> count <= 1 ? null : count - 1);
            }
        }
    }

    public Location createCopy(@Nullable Profile profile, Arena arena) {
        final Cuboid sourceCuboid = arena.getCuboid();
        final World copyWorld = ArenaWorldUtil.getCopyWorld(sourceCuboid.getWorld());
        if (copyWorld == null) {
            for (Player player : Bukkit.getOnlinePlayers())
                if (player.hasPermission("zpp.setup"))
                    Common.sendLang(
                            player,
                            "ARENA.COPY-WORLD-TAKEN",
                            "%arena%",
                            Common.serializeNormalToMMString(arena.getDisplayName()),
                            "%world%",
                            sourceCuboid.getWorld().getName() + "_copy");
            return null;
        }
        final Location newLocation = getAvailableLocation(copyWorld, sourceCuboid);

        Location reference = sourceCuboid.getLowerNE();

        for (Player player : Bukkit.getOnlinePlayers())
            if (player.hasPermission("zpp.setup"))
                Common.sendLang(
                        player,
                        "ARENA.GENERATE-COPY",
                        "%arena%",
                        Common.serializeNormalToMMString(arena.getDisplayName()));

        if (newLocation != null) {
            Location position1 = arena.getPosition1().clone();
            Location position2 = arena.getPosition2().clone();
            position1.setWorld(copyWorld);
            position2.setWorld(copyWorld);

            ArenaCopy arenaCopy =
                    new ArenaCopy(arena.getName() + "_" + (arena.getCopies().size() + 1), arena);
            arenaCopy.setCorner1(newLocation.clone());
            arenaCopy.setCorner2(newLocation
                    .clone()
                    .add(sourceCuboid.getSizeX() - 1, sourceCuboid.getSizeY() - 1, sourceCuboid.getSizeZ() - 1));
            arenaCopy.createCuboid();

            arenaCopy.setPosition1(translateLocation(position1, reference, newLocation));
            arenaCopy.setPosition2(translateLocation(position2, reference, newLocation));

            for (Location ffaPos : arena.getFfaPositions()) {
                Location ffaPosCopy = ffaPos.clone();
                ffaPosCopy.setWorld(copyWorld);
                arenaCopy.getFfaPositions().add(translateLocation(ffaPosCopy, reference, newLocation));
            }

            if (arena.getSpectatorPosition() != null) {
                Location spectatorCopy = arena.getSpectatorPosition().clone();
                spectatorCopy.setWorld(copyWorld);
                arenaCopy.setSpectatorPosition(translateLocation(spectatorCopy, reference, newLocation));
            }

            // Shift Y limits by the same offset as every other location (lower corner to lower corner).
            int yOffset = newLocation.getBlockY() - reference.getBlockY();

            if (arena.isBuildMax()) {
                arenaCopy.setBuildMax(true);
                arenaCopy.setBuildMaxValue(arena.getBuildMaxValue() + yOffset);
            }

            if (arena.isDeadZone()) {
                arenaCopy.setDeadZone(true);
                arenaCopy.setDeadZoneValue(arena.getDeadZoneValue() + yOffset);
            }

            if (arena.getBedLoc1() != null) {
                Location bedLoc1 = arena.getBedLoc1().clone();
                bedLoc1.setWorld(copyWorld);
                bedLoc1 = translateLocation(bedLoc1, reference, newLocation);
                arenaCopy.setBedLoc1(new BedLocation(
                        bedLoc1.getWorld(),
                        bedLoc1.getX(),
                        bedLoc1.getY(),
                        bedLoc1.getZ(),
                        arena.getBedLoc1().getFacing()));
            }

            if (arena.getBedLoc2() != null) {
                Location bedLoc2 = arena.getBedLoc2().clone();
                bedLoc2.setWorld(copyWorld);
                bedLoc2 = translateLocation(bedLoc2, reference, newLocation);
                arenaCopy.setBedLoc2(new BedLocation(
                        bedLoc2.getWorld(),
                        bedLoc2.getX(),
                        bedLoc2.getY(),
                        bedLoc2.getZ(),
                        arena.getBedLoc2().getFacing()));
            }

            if (arena.getPortalLoc1() != null) {
                Location portalLoc1Center = arena.getPortalLoc1().getCenter().clone();
                portalLoc1Center.setWorld(copyWorld);
                portalLoc1Center = translateLocation(portalLoc1Center, reference, newLocation);
                arenaCopy.setPortalLoc1(new PortalLocation(portalLoc1Center));
            }

            if (arena.getPortalLoc2() != null) {
                Location portalLoc2Center = arena.getPortalLoc2().getCenter().clone();
                portalLoc2Center.setWorld(copyWorld);
                portalLoc2Center = translateLocation(portalLoc2Center, reference, newLocation);
                arenaCopy.setPortalLoc2(new PortalLocation(portalLoc2Center));
            }

            arenaCopy.getMainArena().setCopying(true);
            copyingCuboids.add(arenaCopy.getCuboid());
            addCopyingChunks(arenaCopy.getCuboid());

            this.copyArena(profile, arenaCopy, sourceCuboid, reference, newLocation);
        }

        return newLocation;
    }

    private static Location translateLocation(Location original, Location reference, Location newLocation) {
        return new Location(
                newLocation.getWorld(),
                original.getX() - reference.getBlockX() + newLocation.getBlockX(),
                original.getY() - reference.getBlockY() + newLocation.getBlockY(),
                original.getZ() - reference.getBlockZ() + newLocation.getBlockZ(),
                original.getYaw(),
                original.getPitch());
    }

    protected static Location getAvailableLocation(World copyWorld, Cuboid sourceCuboid) {
        final int maxX = sourceCuboid.getSizeX() - 1;
        final int maxY = sourceCuboid.getSizeY() - 1;
        final int maxZ = sourceCuboid.getSizeZ() - 1;

        // Copies start on a chunk boundary (1008 = 63 chunks), so a copy spans as few chunks as possible.
        for (int x = -1000000; x <= 1000000; x = x + 1008) {
            Location location = new Location(copyWorld, x, 60, 0);
            Cuboid candidate = new Cuboid(
                    copyWorld,
                    location.getBlockX(),
                    location.getBlockY(),
                    location.getBlockZ(),
                    location.getBlockX() + maxX,
                    location.getBlockY() + maxY,
                    location.getBlockZ() + maxZ);
            if (!isCuboidContainsLocation(candidate)) {
                return location;
            }
        }
        return null;
    }

    private static boolean overlaps(Cuboid a, Cuboid b) {
        if (!a.getWorld().equals(b.getWorld())) {
            return false;
        }
        return a.getLowerX() <= b.getUpperX()
                && a.getUpperX() >= b.getLowerX()
                && a.getLowerY() <= b.getUpperY()
                && a.getUpperY() >= b.getLowerY()
                && a.getLowerZ() <= b.getUpperZ()
                && a.getUpperZ() >= b.getLowerZ();
    }

    protected static boolean isCuboidContainsLocation(Cuboid candidate) {
        for (Cuboid cuboid : ArenaManager.getInstance().getArenaCuboids().keySet()) {
            if (overlaps(cuboid, candidate)) {
                return true;
            }
        }
        return false;
    }

    protected void copyNormal(
            @Nullable Profile profile, ArenaCopy arenaCopy, Cuboid copyFrom, Location reference, Location newLocation) {
        final World copyWorld = newLocation.getWorld();
        final int offsetX = newLocation.getBlockX() - reference.getBlockX();
        final int offsetY = newLocation.getBlockY() - reference.getBlockY();
        final int offsetZ = newLocation.getBlockZ() - reference.getBlockZ();
        final ActionBar actionBar = profile != null ? profile.getActionBar() : null;

        new ArenaChunkWalk(copyFrom, copyWorld.getMinHeight() - offsetY, copyWorld.getMaxHeight() - 1 - offsetY) {
            @Override
            void acquireTickets(ChunkWork work) {
                for (int cx = (work.minX + offsetX) >> 4; cx <= (work.maxX + offsetX) >> 4; cx++)
                    for (int cz = (work.minZ + offsetZ) >> 4; cz <= (work.maxZ + offsetZ) >> 4; cz++)
                        work.acquireTicket(copyWorld, cx, cz);
            }

            @Override
            void chunkLoaded(ChunkWork work, Chunk chunk) {
                for (BlockState state : chunk.getTileEntities(true))
                    if (copyFrom.contains(state.getLocation()) && state.getY() + offsetY < copyWorld.getMaxHeight())
                        work.blockEntities.add(state);
            }

            @Override
            void visit(ScannedBlock block) {
                Block target = copyWorld.getBlockAt(block.x() + offsetX, block.y() + offsetY, block.z() + offsetZ);
                target.setBlockData(block.blockData(), false);
                if (block.biome() != null && target.getBiome() != block.biome()) target.setBiome(block.biome());
            }

            // Sign text, container contents, skull skins, banner patterns: everything block data does not hold.
            @Override
            void visitBlockEntity(BlockState state) {
                state.copy(new Location(
                                copyWorld, state.getX() + offsetX, state.getY() + offsetY, state.getZ() + offsetZ))
                        .update(true, false);
            }

            @Override
            void progress(double percent) {
                updateProgressActionBar(actionBar, arenaCopy, percent);
            }

            @Override
            void completed() {
                finishCopySuccess(arenaCopy, actionBar);
            }

            @Override
            void failed(Exception error) {
                ZonePractice.getInstance().getLogger().log(Level.WARNING, "Error during arena copy", error);
                finishCopyFailure(arenaCopy, actionBar, error.getMessage());
            }
        }.start();
    }

    protected void deleteNormal(@Nullable final String arena, final Cuboid cuboid) {
        addCopyingChunks(cuboid);
        copyingCuboids.add(cuboid);

        if (!ZonePractice.getInstance().isEnabled()) {
            removeNonPlayerEntities(cuboid);
            finishDelete(arena, cuboid);
            return;
        }

        final World world = cuboid.getWorld();
        final BlockData airData = Material.AIR.createBlockData();

        new ArenaChunkWalk(cuboid, cuboid.getLowerY(), cuboid.getUpperY()) {
            @Override
            void chunkLoaded(ChunkWork work, Chunk chunk) {
                // Newer versions drop the contents of a removed container even without physics.
                for (BlockState state : chunk.getTileEntities(false))
                    if (state instanceof InventoryHolder holder && cuboid.contains(state.getLocation()))
                        holder.getInventory().clear();
            }

            @Override
            void visit(ScannedBlock block) {
                world.getBlockAt(block.x(), block.y(), block.z()).setBlockData(airData, false);
            }

            // After the blocks, so anything they dropped goes too.
            @Override
            void chunkFinished(Chunk chunk) {
                removeChunkEntitiesInCuboid(chunk, cuboid);
            }

            @Override
            void completed() {
                finishDelete(arena, cuboid);
            }

            @Override
            void failed(Exception error) {
                ZonePractice.getInstance().getLogger().log(Level.WARNING, "Error during arena delete", error);
                // The cuboid stays registered, so no new copy is pasted over the leftover blocks.
                removeCopyingChunks(cuboid);
                copyingCuboids.remove(cuboid);
            }
        }.start();
    }

    private static void updateProgressActionBar(@Nullable ActionBar actionBar, ArenaCopy arenaCopy, double percent) {
        if (actionBar == null) return;

        double progress = NumberUtil.roundDouble(percent);
        String message = LanguageManager.getString("ARENA.ACTION-BAR-MSG")
                .replace(
                        "%arena%",
                        Common.serializeNormalToMMString(
                                arenaCopy.getMainArena().getDisplayName()))
                .replace("%progress_bar%", Common.serializeNormalToMMString(StatisticUtil.getProgressBar(progress)))
                .replace("%progress_percent%", Common.serializeNormalToMMString(String.valueOf(progress)));

        actionBar.setMessage(ACTION_BAR_ID, message, -1, ActionBarPriority.HIGH);
    }

    @EventHandler
    public void onBlockPhysic(BlockPhysicsEvent e) {
        int chunkX = e.getBlock().getX() >> 4;
        int chunkZ = e.getBlock().getZ() >> 4;
        long chunkKey = getChunkKey(chunkX, chunkZ);

        if (copyingChunks.containsKey(chunkKey)) {
            e.setCancelled(true);
        }
    }

    private static void endCopying(ArenaCopy arenaCopy, @Nullable ActionBar actionBar) {
        arenaCopy.getMainArena().setCopying(false);

        ArenaCopyUtilListener.getCopyingCuboids().remove(arenaCopy.getCuboid());
        removeCopyingChunks(arenaCopy.getCuboid());
        removeNonPlayerEntities(arenaCopy.getCuboid());

        if (actionBar != null) {
            actionBar.removeMessage(ACTION_BAR_ID);
        }
    }

    /**
     * Removes all non-player entities inside a cuboid (strictly bounded by cuboid containment).
     * Skips hologram text displays and clears container entities before removal to prevent item drops.
     */
    protected static void removeNonPlayerEntities(Cuboid cuboid) {
        cuboid.getEntities().forEach(ArenaCopyUtilListener::removeNonPlayerEntity);
    }

    private static void removeChunkEntitiesInCuboid(Chunk chunk, Cuboid cuboid) {
        for (Entity entity : chunk.getEntities()) {
            if (!cuboid.contains(entity.getLocation())) continue;
            removeNonPlayerEntity(entity);
        }
    }

    private static void removeNonPlayerEntity(Entity entity) {
        if (entity == null || entity instanceof Player || !entity.isValid()) return;
        if (dev.nandi0813.practice.manager.leaderboard.hologram.TextDisplayFactory.isHologramTextDisplay(entity)) {
            return;
        }
        BlockUtil.clearAllMetadata(entity);
        if (entity instanceof InventoryHolder holder) {
            holder.getInventory().clear();
        }
        entity.remove();
    }

    private void completeCopy(ArenaCopy arenaCopy) {
        if (arenaCopy.getPortalLoc1() != null) {
            arenaCopy.getPortalLoc1().setPortal();
        }
        if (arenaCopy.getPortalLoc2() != null) {
            arenaCopy.getPortalLoc2().setPortal();
        }

        arenaCopy.getMainArena().getCopies().add(arenaCopy);
        ArenaGUISetupManager.update(arenaCopy.getMainArena(), GUIType.Arena_Copy);
        ArenaGUISetupManager.update(arenaCopy.getMainArena(), GUIType.Arena_Main);
        var summaryGui = GUIManager.getInstance().searchGUI(GUIType.Arena_Summary);
        if (summaryGui != null) summaryGui.update();
    }

    private void finishCopySuccess(ArenaCopy arenaCopy, @Nullable ActionBar actionBar) {
        endCopying(arenaCopy, actionBar);
        completeCopy(arenaCopy);

        for (Player player : Bukkit.getOnlinePlayers()) {
            if (player.hasPermission("zpp.setup")) {
                Common.sendLang(
                        player,
                        "ARENA.COPY-GENERATED",
                        "%arena%",
                        arenaCopy.getMainArena().getDisplayName());
            }
        }
    }

    private void finishCopyFailure(ArenaCopy arenaCopy, @Nullable ActionBar actionBar, @Nullable String errorMessage) {
        endCopying(arenaCopy, actionBar);
        // Pasting skips air, so blocks left here would end up in the next copy. The spot stays reserved until cleared.
        deleteArena(null, arenaCopy.getCuboid());

        for (Player player : Bukkit.getOnlinePlayers()) {
            if (player.hasPermission("zpp.setup")) {
                Common.sendLang(
                        player,
                        "ARENA.ERROR-DURING-COPY-GENERATE",
                        "%arena%",
                        Common.serializeNormalToMMString(
                                arenaCopy.getMainArena().getDisplayName()));
            }
        }

        if (errorMessage != null && !errorMessage.isBlank()) {
            Common.sendConsoleMMMessage("<red>Error: " + errorMessage);
        }
    }

    private void finishDelete(@Nullable String arena, Cuboid cuboid) {
        removeCopyingChunks(cuboid);
        copyingCuboids.remove(cuboid);
        ArenaManager.getInstance().getArenaCuboids().remove(cuboid);
        if (arena == null) return;

        for (Player player : Bukkit.getOnlinePlayers()) {
            if (player.hasPermission("zpp.setup")) {
                Common.sendLang(player, "ARENA.LAST-COPY-DELETED", "%arena%", arena);
            }
        }
    }

    protected void copyArena(
            @Nullable Profile profile, ArenaCopy arenaCopy, Cuboid copyFrom, Location reference, Location newLocation) {
        if (SoftDependUtil.isFAWE_ENABLED && PermanentConfig.ARENA_COPY_FAWE_ENABLED) {
            final ActionBar actionBar = profile != null ? profile.getActionBar() : null;
            FaweUtil.copyFAWEAsync(copyFrom, reference, newLocation, success -> {
                if (success) {
                    finishCopySuccess(arenaCopy, actionBar);
                } else {
                    finishCopyFailure(arenaCopy, actionBar, null);
                }
            });
        } else {
            this.copyNormal(profile, arenaCopy, copyFrom, reference, newLocation);
        }
    }

    /** Clears the copy's blocks and frees its spot. A null arena name skips the "copy deleted" message. */
    public void deleteArena(@Nullable final String arena, final Cuboid cuboid) {
        if (SoftDependUtil.isFAWE_ENABLED) {
            removeNonPlayerEntities(cuboid);
            addCopyingChunks(cuboid);
            copyingCuboids.add(cuboid);
            FaweUtil.deleteFAWEAsync(cuboid, () -> finishDelete(arena, cuboid));
        } else {
            deleteNormal(arena, cuboid);
        }
    }
}
