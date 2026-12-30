package dev.nandi0813.practice.manager.arena.listener;

import dev.nandi0813.practice.ZonePractice;
import dev.nandi0813.practice.manager.arena.ArenaManager;
import dev.nandi0813.practice.manager.arena.arenas.Arena;
import dev.nandi0813.practice.manager.arena.arenas.ArenaCopy;
import dev.nandi0813.practice.manager.arena.util.ArenaChunkTickets;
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
import lombok.Getter;
import org.bukkit.Bukkit;
import org.bukkit.Chunk;
import org.bukkit.ChunkSnapshot;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Biome;
import org.bukkit.block.Block;
import org.bukkit.block.Container;
import org.bukkit.block.data.BlockData;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockPhysicsEvent;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.scheduler.BukkitRunnable;
import org.jetbrains.annotations.Nullable;

public class ArenaCopyUtilListener implements Listener {

    private static final long COPY_TICK_BUDGET_NANOS = 4_000_000L;
    private static final int MIN_OPS_PER_TICK = 10;
    private static final int CHUNK_WAIT_LIMIT_TICKS = 600;
    private static final String ACTION_BAR_ID = "arena_copy";

    @Getter
    private static List<Cuboid> copyingCuboids = new ArrayList<>();

    // Reference-counted chunk-based physics blocker (O(1) lookup, safe under concurrent copies/deletes)
    private static final Map<Long, Integer> copyingChunks = new HashMap<>();

    private record HeldTicket(World world, int cx, int cz) {}

    private record CopiedBlock(
            int x,
            int y,
            int z,
            BlockData blockData,
            @Nullable Biome biome) {}

    private record BlockCoord(int x, int y, int z) {}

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
        final World sourceWorld = copyFrom.getWorld();
        final World copyWorld = newLocation.getWorld();
        final int offsetX = newLocation.getBlockX() - reference.getBlockX();
        final int offsetY = newLocation.getBlockY() - reference.getBlockY();
        final int offsetZ = newLocation.getBlockZ() - reference.getBlockZ();
        final ActionBar actionBar = profile != null ? profile.getActionBar() : null;

        final List<long[]> sourceChunks = collectChunkCoords(copyFrom);
        if (sourceChunks.isEmpty()) {
            finishCopySuccess(arenaCopy, actionBar);
            return;
        }

        new BukkitRunnable() {
            private enum Phase {
                LOAD_CHUNK,
                SCAN_ASYNC,
                SCAN_SYNC,
                PASTE
            }

            private Phase phase = Phase.LOAD_CHUNK;
            private int chunkIdx = 0;
            private int waitTicks = 0;
            private boolean ticketsRequested = false;
            private boolean snapshotSupported = true;
            private final List<HeldTicket> heldTickets = new ArrayList<>();

            // Current chunk bounds in source world
            private int scx;
            private int scz;
            private int minX;
            private int maxX;
            private int minY;
            private int maxY;
            private int minZ;
            private int maxZ;

            // Async scan handoff
            private volatile List<CopiedBlock> scannedBlocks;
            private volatile boolean scanDone;
            private volatile Throwable scanError;

            // Sync scan fallback cursor (used only when ChunkSnapshot is unsupported, e.g. MockBukkit)
            private int syncX;
            private int syncY;
            private int syncZ;

            private int pasteIndex;

            @Override
            public void run() {
                if (!ZonePractice.getInstance().isEnabled()) {
                    releaseTickets(heldTickets);
                    finishCopyFailure(this, arenaCopy, actionBar, null);
                    return;
                }

                long tickStart = System.nanoTime();
                try {
                    switch (phase) {
                        case LOAD_CHUNK -> {
                            long[] coords = sourceChunks.get(chunkIdx);
                            scx = (int) coords[0];
                            scz = (int) coords[1];
                            minX = Math.max(copyFrom.getLowerX(), scx << 4);
                            maxX = Math.min(copyFrom.getUpperX(), (scx << 4) + 15);
                            minZ = Math.max(copyFrom.getLowerZ(), scz << 4);
                            maxZ = Math.min(copyFrom.getUpperZ(), (scz << 4) + 15);
                            minY = Math.max(copyFrom.getLowerY(), sourceWorld.getMinHeight());
                            maxY = Math.min(copyFrom.getUpperY(), sourceWorld.getMaxHeight() - 1);
                            minY = Math.max(minY, copyWorld.getMinHeight() - offsetY);
                            maxY = Math.min(maxY, copyWorld.getMaxHeight() - 1 - offsetY);

                            if (!ticketsRequested) {
                                acquireTicket(heldTickets, sourceWorld, scx, scz);
                                int tMinX = (minX + offsetX) >> 4;
                                int tMaxX = (maxX + offsetX) >> 4;
                                int tMinZ = (minZ + offsetZ) >> 4;
                                int tMaxZ = (maxZ + offsetZ) >> 4;
                                for (int tcx = tMinX; tcx <= tMaxX; tcx++) {
                                    for (int tcz = tMinZ; tcz <= tMaxZ; tcz++) {
                                        acquireTicket(heldTickets, copyWorld, tcx, tcz);
                                    }
                                }
                                ticketsRequested = true;
                                waitTicks = 0;
                            }

                            if (!ensureTicketsLoaded(heldTickets)) {
                                if (++waitTicks > CHUNK_WAIT_LIMIT_TICKS) {
                                    throw new IllegalStateException(
                                            "Timed out waiting for chunks around (" + scx + ", " + scz + ") to load");
                                }
                                return;
                            }

                            Chunk sourceChunk = sourceWorld.getChunkAt(scx, scz);
                            ChunkSnapshot snapshot = snapshotSupported ? captureSnapshot(sourceChunk, minY) : null;
                            if (snapshot == null) snapshotSupported = false;
                            scannedBlocks = new ArrayList<>();
                            if (snapshot != null) {
                                scanDone = false;
                                scanError = null;
                                phase = Phase.SCAN_ASYNC;
                                final int worldMinHeight = sourceWorld.getMinHeight();
                                final int fMinX = minX;
                                final int fMaxX = maxX;
                                final int fMinY = minY;
                                final int fMaxY = maxY;
                                final int fMinZ = minZ;
                                final int fMaxZ = maxZ;
                                Bukkit.getScheduler().runTaskAsynchronously(ZonePractice.getInstance(), () -> {
                                    try {
                                        scannedBlocks = scanSnapshotForCopy(
                                                snapshot, worldMinHeight, fMinX, fMaxX, fMinY, fMaxY, fMinZ, fMaxZ);
                                    } catch (Throwable t) {
                                        scanError = t;
                                    } finally {
                                        scanDone = true;
                                    }
                                });
                            } else {
                                syncX = minX;
                                syncY = minY;
                                syncZ = minZ;
                                phase = Phase.SCAN_SYNC;
                            }
                        }
                        case SCAN_ASYNC -> {
                            if (!scanDone) return;
                            if (scanError != null) {
                                if (scanError instanceof UnsupportedOperationException
                                        || scanError instanceof AbstractMethodError) {
                                    scannedBlocks = new ArrayList<>();
                                    syncX = minX;
                                    syncY = minY;
                                    syncZ = minZ;
                                    phase = Phase.SCAN_SYNC;
                                    return;
                                }
                                throw new RuntimeException(scanError.getMessage(), scanError);
                            }
                            pasteIndex = 0;
                            phase = Phase.PASTE;
                        }
                        case SCAN_SYNC -> {
                            int checks = 0;
                            int maxChecks = PermanentConfig.ARENA_COPY_MAX_CHECKS;
                            while (syncY <= maxY && checks < maxChecks) {
                                if (checks >= MIN_OPS_PER_TICK && !withinBudget(tickStart)) break;
                                Block block = sourceWorld.getBlockAt(syncX, syncY, syncZ);
                                checks++;
                                Material type = block.getType();
                                if (!type.isAir()) {
                                    scannedBlocks.add(new CopiedBlock(
                                            syncX,
                                            syncY,
                                            syncZ,
                                            block.getBlockData().clone(),
                                            safeBiome(block)));
                                }
                                if (++syncX > maxX) {
                                    syncX = minX;
                                    if (++syncZ > maxZ) {
                                        syncZ = minZ;
                                        syncY++;
                                    }
                                }
                            }
                            if (syncY > maxY) {
                                pasteIndex = 0;
                                phase = Phase.PASTE;
                            }
                        }
                        case PASTE -> {
                            List<CopiedBlock> batch = scannedBlocks;
                            int changes = 0;
                            int maxChanges = PermanentConfig.ARENA_COPY_MAX_CHANGES;
                            while (pasteIndex < batch.size() && changes < maxChanges) {
                                if (changes >= MIN_OPS_PER_TICK && !withinBudget(tickStart)) break;
                                CopiedBlock entry = batch.get(pasteIndex++);
                                Block target =
                                        copyWorld.getBlockAt(entry.x + offsetX, entry.y + offsetY, entry.z + offsetZ);
                                pasteBlock(sourceWorld, entry, target);
                                changes++;
                            }

                            if (pasteIndex >= batch.size()) {
                                releaseTickets(heldTickets);
                                ticketsRequested = false;
                                scannedBlocks = null;
                                chunkIdx++;
                                if (chunkIdx >= sourceChunks.size()) {
                                    this.cancel();
                                    finishCopySuccess(arenaCopy, actionBar);
                                    return;
                                }
                                phase = Phase.LOAD_CHUNK;
                            }
                        }
                    }

                    updateProgressActionBar(
                            actionBar, arenaCopy, chunkIdx, sourceChunks.size(), phase, scannedBlocks, pasteIndex);
                } catch (Exception e) {
                    releaseTickets(heldTickets);
                    ZonePractice.getInstance()
                            .getLogger()
                            .log(java.util.logging.Level.WARNING, "Error during arena copy", e);
                    finishCopyFailure(this, arenaCopy, actionBar, e.getMessage());
                }
            }
        }.runTaskTimer(ZonePractice.getInstance(), 0L, 1L);
    }

    protected void deleteNormal(@Nullable final String arena, final Cuboid cuboid) {
        final World world = cuboid.getWorld();
        final List<long[]> chunks = collectChunkCoords(cuboid);

        addCopyingChunks(cuboid);
        copyingCuboids.add(cuboid);

        if (!ZonePractice.getInstance().isEnabled() || chunks.isEmpty()) {
            removeNonPlayerEntities(cuboid);
            finishDelete(arena, cuboid);
            return;
        }

        final BlockData airData = Material.AIR.createBlockData();

        new BukkitRunnable() {
            private enum Phase {
                LOAD_CHUNK,
                SCAN_ASYNC,
                SCAN_SYNC,
                CLEAR
            }

            private Phase phase = Phase.LOAD_CHUNK;
            private int chunkIdx = 0;
            private int waitTicks = 0;
            private boolean ticketsRequested = false;
            private boolean snapshotSupported = true;
            private final List<HeldTicket> heldTickets = new ArrayList<>();

            private int cx;
            private int cz;
            private int minX;
            private int maxX;
            private int minY;
            private int maxY;
            private int minZ;
            private int maxZ;

            private volatile List<BlockCoord> nonAirBlocks;
            private volatile boolean scanDone;
            private volatile Throwable scanError;

            private int syncX;
            private int syncY;
            private int syncZ;
            private int clearIndex;

            @Override
            public void run() {
                if (!ZonePractice.getInstance().isEnabled()) {
                    releaseTickets(heldTickets);
                    this.cancel();
                    finishDelete(arena, cuboid);
                    return;
                }

                long tickStart = System.nanoTime();
                try {
                    switch (phase) {
                        case LOAD_CHUNK -> {
                            long[] coords = chunks.get(chunkIdx);
                            cx = (int) coords[0];
                            cz = (int) coords[1];
                            minX = Math.max(cuboid.getLowerX(), cx << 4);
                            maxX = Math.min(cuboid.getUpperX(), (cx << 4) + 15);
                            minZ = Math.max(cuboid.getLowerZ(), cz << 4);
                            maxZ = Math.min(cuboid.getUpperZ(), (cz << 4) + 15);
                            minY = Math.max(cuboid.getLowerY(), world.getMinHeight());
                            maxY = Math.min(cuboid.getUpperY(), world.getMaxHeight() - 1);

                            if (!ticketsRequested) {
                                acquireTicket(heldTickets, world, cx, cz);
                                ticketsRequested = true;
                                waitTicks = 0;
                            }

                            if (!ensureTicketsLoaded(heldTickets)) {
                                if (++waitTicks > CHUNK_WAIT_LIMIT_TICKS) {
                                    throw new IllegalStateException(
                                            "Timed out waiting for chunk (" + cx + ", " + cz + ") to load");
                                }
                                return;
                            }

                            Chunk chunk = world.getChunkAt(cx, cz);
                            removeChunkEntitiesInCuboid(chunk, cuboid);

                            ChunkSnapshot snapshot = snapshotSupported ? captureSnapshot(chunk, minY) : null;
                            if (snapshot == null) snapshotSupported = false;
                            nonAirBlocks = new ArrayList<>();
                            if (snapshot != null) {
                                scanDone = false;
                                scanError = null;
                                phase = Phase.SCAN_ASYNC;
                                final int worldMinHeight = world.getMinHeight();
                                final int fMinX = minX;
                                final int fMaxX = maxX;
                                final int fMinY = minY;
                                final int fMaxY = maxY;
                                final int fMinZ = minZ;
                                final int fMaxZ = maxZ;
                                Bukkit.getScheduler().runTaskAsynchronously(ZonePractice.getInstance(), () -> {
                                    try {
                                        nonAirBlocks = scanSnapshotForDelete(
                                                snapshot, worldMinHeight, fMinX, fMaxX, fMinY, fMaxY, fMinZ, fMaxZ);
                                    } catch (Throwable t) {
                                        scanError = t;
                                    } finally {
                                        scanDone = true;
                                    }
                                });
                            } else {
                                syncX = minX;
                                syncY = minY;
                                syncZ = minZ;
                                phase = Phase.SCAN_SYNC;
                            }
                        }
                        case SCAN_ASYNC -> {
                            if (!scanDone) return;
                            if (scanError != null) {
                                if (scanError instanceof UnsupportedOperationException
                                        || scanError instanceof AbstractMethodError) {
                                    nonAirBlocks = new ArrayList<>();
                                    syncX = minX;
                                    syncY = minY;
                                    syncZ = minZ;
                                    phase = Phase.SCAN_SYNC;
                                    return;
                                }
                                throw new RuntimeException(scanError.getMessage(), scanError);
                            }
                            clearIndex = 0;
                            phase = Phase.CLEAR;
                        }
                        case SCAN_SYNC -> {
                            int checks = 0;
                            int maxChecks = PermanentConfig.ARENA_COPY_MAX_CHECKS;
                            while (syncY <= maxY && checks < maxChecks) {
                                if (checks >= MIN_OPS_PER_TICK && !withinBudget(tickStart)) break;
                                Block block = world.getBlockAt(syncX, syncY, syncZ);
                                checks++;
                                if (!block.getType().isAir()) {
                                    nonAirBlocks.add(new BlockCoord(syncX, syncY, syncZ));
                                }
                                if (++syncX > maxX) {
                                    syncX = minX;
                                    if (++syncZ > maxZ) {
                                        syncZ = minZ;
                                        syncY++;
                                    }
                                }
                            }
                            if (syncY > maxY) {
                                clearIndex = 0;
                                phase = Phase.CLEAR;
                            }
                        }
                        case CLEAR -> {
                            List<BlockCoord> batch = nonAirBlocks;
                            int changes = 0;
                            int maxChanges = PermanentConfig.ARENA_COPY_MAX_CHANGES;
                            while (clearIndex < batch.size() && changes < maxChanges) {
                                if (changes >= MIN_OPS_PER_TICK && !withinBudget(tickStart)) break;
                                BlockCoord coord = batch.get(clearIndex++);
                                Block block = world.getBlockAt(coord.x, coord.y, coord.z);
                                // Newer versions drop the contents of a removed container even without physics.
                                if (isContainerMaterial(block.getType())
                                        && block.getState() instanceof Container container)
                                    container.getInventory().clear();
                                block.setBlockData(airData, false);
                                changes++;
                            }

                            if (clearIndex >= batch.size()) {
                                releaseTickets(heldTickets);
                                ticketsRequested = false;
                                nonAirBlocks = null;
                                chunkIdx++;
                                if (chunkIdx >= chunks.size()) {
                                    this.cancel();
                                    finishDelete(arena, cuboid);
                                    return;
                                }
                                phase = Phase.LOAD_CHUNK;
                            }
                        }
                    }
                } catch (Exception e) {
                    releaseTickets(heldTickets);
                    this.cancel();
                    ZonePractice.getInstance()
                            .getLogger()
                            .log(java.util.logging.Level.WARNING, "Error during arena delete", e);
                    Common.sendConsoleMMMessage("<red>Error: " + e.getMessage());
                    // The cuboid stays registered, so no new copy is pasted over the leftover blocks.
                    removeCopyingChunks(cuboid);
                    copyingCuboids.remove(cuboid);
                }
            }
        }.runTaskTimer(ZonePractice.getInstance(), 0L, 1L);
    }

    private static List<long[]> collectChunkCoords(Cuboid cuboid) {
        int minChunkX = cuboid.getLowerX() >> 4;
        int maxChunkX = cuboid.getUpperX() >> 4;
        int minChunkZ = cuboid.getLowerZ() >> 4;
        int maxChunkZ = cuboid.getUpperZ() >> 4;

        List<long[]> chunks = new ArrayList<>((maxChunkX - minChunkX + 1) * (maxChunkZ - minChunkZ + 1));
        for (int cx = minChunkX; cx <= maxChunkX; cx++) {
            for (int cz = minChunkZ; cz <= maxChunkZ; cz++) {
                chunks.add(new long[] {cx, cz});
            }
        }
        return chunks;
    }

    private static void acquireTicket(List<HeldTicket> heldTickets, World world, int cx, int cz) {
        ArenaChunkTickets.acquire(world, cx, cz, ArenaChunkTickets.Priority.CLEANUP);
        heldTickets.add(new HeldTicket(world, cx, cz));
    }

    private static boolean ensureTicketsLoaded(List<HeldTicket> heldTickets) {
        boolean allLoaded = true;
        for (HeldTicket ticket : heldTickets) {
            if (!ticket.world.isChunkLoaded(ticket.cx, ticket.cz)) {
                ArenaChunkTickets.ensureLoading(ticket.world, ticket.cx, ticket.cz, ArenaChunkTickets.Priority.CLEANUP);
                allLoaded = false;
            }
        }
        return allLoaded;
    }

    private static void releaseTickets(List<HeldTicket> heldTickets) {
        for (HeldTicket ticket : heldTickets) {
            ArenaChunkTickets.release(ticket.world, ticket.cx, ticket.cz);
        }
        heldTickets.clear();
    }

    private static boolean withinBudget(long tickStart) {
        return System.nanoTime() - tickStart < COPY_TICK_BUDGET_NANOS;
    }

    @Nullable
    private static ChunkSnapshot captureSnapshot(Chunk chunk, int probeY) {
        try {
            ChunkSnapshot snapshot = chunk.getChunkSnapshot(false, true, false);
            if (snapshot == null) return null;
            // Verify full snapshot support (MockBukkit's ChunkSnapshotMock throws NPE/UOE here).
            snapshot.isSectionEmpty(0);
            if (snapshot.getBlockData(0, probeY, 0) == null || snapshot.getBlockType(0, probeY, 0) == null) {
                return null;
            }
            return snapshot;
        } catch (RuntimeException | AbstractMethodError e) {
            return null;
        }
    }

    private static List<CopiedBlock> scanSnapshotForCopy(
            ChunkSnapshot snapshot, int worldMinHeight, int minX, int maxX, int minY, int maxY, int minZ, int maxZ) {
        List<CopiedBlock> result = new ArrayList<>();
        int startSection = (minY - worldMinHeight) >> 4;
        int endSection = (maxY - worldMinHeight) >> 4;

        for (int section = startSection; section <= endSection; section++) {
            if (section >= 0 && snapshot.isSectionEmpty(section)) continue;
            int secMinY = Math.max(minY, worldMinHeight + (section << 4));
            int secMaxY = Math.min(maxY, worldMinHeight + (section << 4) + 15);

            // Bottom-up Y order keeps gravity/attached blocks stable when pasted.
            for (int y = secMinY; y <= secMaxY; y++) {
                for (int x = minX; x <= maxX; x++) {
                    int rx = x & 15;
                    for (int z = minZ; z <= maxZ; z++) {
                        int rz = z & 15;
                        BlockData data = snapshot.getBlockData(rx, y, rz);
                        if (data.getMaterial().isAir()) continue;
                        result.add(new CopiedBlock(x, y, z, data, safeSnapshotBiome(snapshot, rx, y, rz)));
                    }
                }
            }
        }
        return result;
    }

    private static List<BlockCoord> scanSnapshotForDelete(
            ChunkSnapshot snapshot, int worldMinHeight, int minX, int maxX, int minY, int maxY, int minZ, int maxZ) {
        List<BlockCoord> result = new ArrayList<>();
        int startSection = (minY - worldMinHeight) >> 4;
        int endSection = (maxY - worldMinHeight) >> 4;

        for (int section = startSection; section <= endSection; section++) {
            if (section >= 0 && snapshot.isSectionEmpty(section)) continue;
            int secMinY = Math.max(minY, worldMinHeight + (section << 4));
            int secMaxY = Math.min(maxY, worldMinHeight + (section << 4) + 15);

            for (int y = secMinY; y <= secMaxY; y++) {
                for (int x = minX; x <= maxX; x++) {
                    int rx = x & 15;
                    for (int z = minZ; z <= maxZ; z++) {
                        int rz = z & 15;
                        if (!snapshot.getBlockType(rx, y, rz).isAir()) {
                            result.add(new BlockCoord(x, y, z));
                        }
                    }
                }
            }
        }
        return result;
    }

    private static void pasteBlock(World sourceWorld, CopiedBlock entry, Block target) {
        try {
            target.setBlockData(entry.blockData, false);
            if (entry.biome != null && safeBiome(target) != entry.biome) {
                target.setBiome(entry.biome);
            }
            if (isContainerMaterial(entry.blockData.getMaterial())) {
                Block sourceBlock = sourceWorld.getBlockAt(entry.x, entry.y, entry.z);
                if (sourceBlock.getState() instanceof Container sourceContainer
                        && target.getState() instanceof Container targetContainer) {
                    // Snapshot inventories hold one chest half; the live one spans both and update() overwrites it.
                    targetContainer
                            .getSnapshotInventory()
                            .setContents(sourceContainer.getSnapshotInventory().getContents());
                    targetContainer.update(true, false);
                }
            }
        } catch (Exception e) {
            target.setType(entry.blockData.getMaterial(), false);
        }
    }

    private static boolean isContainerMaterial(Material material) {
        return switch (material) {
            case CHEST,
                    TRAPPED_CHEST,
                    BARREL,
                    DISPENSER,
                    DROPPER,
                    HOPPER,
                    FURNACE,
                    BLAST_FURNACE,
                    SMOKER,
                    BREWING_STAND,
                    CRAFTER -> true;
            default ->
                material.name().endsWith("SHULKER_BOX") || material.name().endsWith("COPPER_CHEST");
        };
    }

    @Nullable
    private static Biome safeBiome(Block block) {
        try {
            return block.getBiome();
        } catch (UnsupportedOperationException | AbstractMethodError e) {
            return null;
        }
    }

    @Nullable
    private static Biome safeSnapshotBiome(ChunkSnapshot snapshot, int rx, int y, int rz) {
        try {
            return snapshot.getBiome(rx, y, rz);
        } catch (UnsupportedOperationException | AbstractMethodError e) {
            return null;
        }
    }

    private static void updateProgressActionBar(
            @Nullable ActionBar actionBar,
            ArenaCopy arenaCopy,
            int chunkIdx,
            int totalChunks,
            Object phase,
            @Nullable List<CopiedBlock> batch,
            int pasteIndex) {
        if (actionBar == null || totalChunks <= 0) return;

        double subChunk = 0.0;
        if (batch != null && !batch.isEmpty()) {
            subChunk = (double) pasteIndex / batch.size();
        }
        double progress = NumberUtil.roundDouble(((chunkIdx + subChunk) / totalChunks) * 100.0);
        if (progress > 100.0) progress = 100.0;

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

    protected static void cancelTask(
            @Nullable BukkitRunnable runnable, ArenaCopy arenaCopy, @Nullable ActionBar actionBar, String actionBarId) {
        if (runnable != null) runnable.cancel();
        arenaCopy.getMainArena().setCopying(false);

        ArenaCopyUtilListener.getCopyingCuboids().remove(arenaCopy.getCuboid());
        removeCopyingChunks(arenaCopy.getCuboid());
        removeNonPlayerEntities(arenaCopy.getCuboid());

        if (actionBar != null) {
            actionBar.removeMessage(actionBarId);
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

    protected void copyBlock(Block oldBlock, Block newBlock) {
        try {
            newBlock.setBlockData(oldBlock.getBlockData().clone(), false);
            Biome biome = safeBiome(oldBlock);
            if (biome != null && safeBiome(newBlock) != biome) {
                newBlock.setBiome(biome);
            }
        } catch (Exception e) {
            newBlock.setType(oldBlock.getType(), false);
        }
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
        cancelTask(null, arenaCopy, actionBar, ACTION_BAR_ID);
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

    private void finishCopyFailure(
            @Nullable BukkitRunnable runnable,
            ArenaCopy arenaCopy,
            @Nullable ActionBar actionBar,
            @Nullable String errorMessage) {
        cancelTask(runnable, arenaCopy, actionBar, ACTION_BAR_ID);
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
                    finishCopyFailure(null, arenaCopy, actionBar, null);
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
