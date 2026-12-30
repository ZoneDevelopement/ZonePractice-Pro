package dev.nandi0813.practice.manager.arena.listener;

import dev.nandi0813.practice.ZonePractice;
import dev.nandi0813.practice.manager.arena.util.ArenaChunkTickets;
import dev.nandi0813.practice.util.Cuboid;
import dev.nandi0813.practice.util.PermanentConfig;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import org.bukkit.Bukkit;
import org.bukkit.Chunk;
import org.bukkit.ChunkSnapshot;
import org.bukkit.World;
import org.bukkit.block.Biome;
import org.bukkit.block.Block;
import org.bukkit.block.BlockState;
import org.bukkit.block.data.BlockData;
import org.bukkit.scheduler.BukkitRunnable;
import org.jetbrains.annotations.Nullable;

/**
 * Visits every non-air block of a cuboid chunk by chunk, within a per-tick budget. The next chunks load and are scanned
 * off the main thread while the current one is processed, so chunk loads do not hold up the work.
 */
abstract class ArenaChunkWalk extends BukkitRunnable {

    private static final long TICK_BUDGET_NANOS = 4_000_000L;
    private static final int MIN_OPS_PER_TICK = 10;
    private static final int CHUNK_WAIT_LIMIT_TICKS = 600;
    private static final int CHUNKS_AHEAD = 4;

    record ScannedBlock(
            int x,
            int y,
            int z,
            BlockData blockData,
            @Nullable Biome biome) {}

    private record HeldTicket(World world, int cx, int cz) {}

    private final World world;
    private final Cuboid cuboid;
    private final int minY;
    private final int maxY;
    private final int chunkCount;
    private final ArrayDeque<int[]> waiting = new ArrayDeque<>();
    private final ArrayDeque<ChunkWork> active = new ArrayDeque<>();
    private int finished;
    private boolean snapshotSupported = true;

    /** Visits the blocks between minY and maxY, clamped to the cuboid and the world. */
    ArenaChunkWalk(Cuboid cuboid, int minY, int maxY) {
        this.world = cuboid.getWorld();
        this.cuboid = cuboid;
        this.minY = Math.max(minY, Math.max(cuboid.getLowerY(), world.getMinHeight()));
        this.maxY = Math.min(maxY, Math.min(cuboid.getUpperY(), world.getMaxHeight() - 1));
        for (int cx = cuboid.getLowerX() >> 4; cx <= cuboid.getUpperX() >> 4; cx++)
            for (int cz = cuboid.getLowerZ() >> 4; cz <= cuboid.getUpperZ() >> 4; cz++) waiting.add(new int[] {cx, cz});
        this.chunkCount = waiting.size();
    }

    /** Requests chunks needed besides the visited one. */
    void acquireTickets(ChunkWork work) {}

    /** Runs once the chunk is loaded, before it is scanned. */
    void chunkLoaded(ChunkWork work, Chunk chunk) {}

    abstract void visit(ScannedBlock block);

    /** Runs for each block entity of the chunk after all its blocks were visited. */
    void visitBlockEntity(BlockState state) {}

    void chunkFinished(Chunk chunk) {}

    void progress(double percent) {}

    abstract void completed();

    abstract void failed(Exception error);

    void start() {
        runTaskTimer(ZonePractice.getInstance(), 0L, 1L);
    }

    @Override
    public void run() {
        long tickStart = System.nanoTime();
        try {
            while (active.size() < CHUNKS_AHEAD && !waiting.isEmpty()) active.add(new ChunkWork(waiting.poll()));
            for (ChunkWork work : active) work.prepare(tickStart);

            int ops = 0;
            ChunkWork work;
            while ((work = active.peek()) != null && work.ready) {
                while (work.hasNext()
                        && ops < PermanentConfig.ARENA_COPY_MAX_CHANGES
                        && (ops < MIN_OPS_PER_TICK || withinBudget(tickStart))) {
                    work.visitNext();
                    ops++;
                }
                if (work.hasNext()) break;
                chunkFinished(world.getChunkAt(work.cx, work.cz));
                work.releaseTickets();
                active.poll();
                finished++;
            }

            if (finished < chunkCount) {
                progress((finished + (work == null ? 0.0 : work.progress())) / chunkCount * 100.0);
                return;
            }
        } catch (Exception e) {
            cancel();
            active.forEach(ChunkWork::releaseTickets);
            failed(e);
            return;
        }
        cancel();
        completed();
    }

    private static boolean withinBudget(long tickStart) {
        return System.nanoTime() - tickStart < TICK_BUDGET_NANOS;
    }

    final class ChunkWork {
        final int cx;
        final int cz;
        final int minX;
        final int maxX;
        final int minZ;
        final int maxZ;
        final List<BlockState> blockEntities = new ArrayList<>();

        private final List<HeldTicket> tickets = new ArrayList<>();
        private int waitTicks;
        private boolean loaded;
        private boolean ready;
        private int next;

        // Written by the async scan; scanDone is set last.
        private List<ScannedBlock> blocks = new ArrayList<>();
        private Throwable scanError;
        private volatile boolean scanDone;

        // Cursor of the main-thread scan, used only without ChunkSnapshot support (MockBukkit).
        private boolean syncScan;
        private int syncX;
        private int syncY;
        private int syncZ;

        private ChunkWork(int[] chunk) {
            this.cx = chunk[0];
            this.cz = chunk[1];
            this.minX = Math.max(cuboid.getLowerX(), cx << 4);
            this.maxX = Math.min(cuboid.getUpperX(), (cx << 4) + 15);
            this.minZ = Math.max(cuboid.getLowerZ(), cz << 4);
            this.maxZ = Math.min(cuboid.getUpperZ(), (cz << 4) + 15);
            acquireTicket(world, cx, cz);
            ArenaChunkWalk.this.acquireTickets(this);
        }

        void acquireTicket(World ticketWorld, int ticketX, int ticketZ) {
            ArenaChunkTickets.acquire(ticketWorld, ticketX, ticketZ, ArenaChunkTickets.Priority.CLEANUP);
            tickets.add(new HeldTicket(ticketWorld, ticketX, ticketZ));
        }

        private void releaseTickets() {
            for (HeldTicket ticket : tickets) ArenaChunkTickets.release(ticket.world, ticket.cx, ticket.cz);
            tickets.clear();
        }

        private boolean ticketsLoaded() {
            boolean allLoaded = true;
            for (HeldTicket ticket : tickets) {
                if (ticket.world.isChunkLoaded(ticket.cx, ticket.cz)) continue;
                ArenaChunkTickets.ensureLoading(ticket.world, ticket.cx, ticket.cz, ArenaChunkTickets.Priority.CLEANUP);
                allLoaded = false;
            }
            return allLoaded;
        }

        private void prepare(long tickStart) {
            if (ready) return;
            if (!loaded) {
                if (!ticketsLoaded()) {
                    if (++waitTicks > CHUNK_WAIT_LIMIT_TICKS)
                        throw new IllegalStateException("Timed out waiting for chunk (" + cx + ", " + cz + ") to load");
                    return;
                }
                loaded = true;
                Chunk chunk = world.getChunkAt(cx, cz);
                chunkLoaded(this, chunk);
                startScan(chunk);
            }
            if (syncScan) scanStep(tickStart);
            if (!scanDone) return;
            if (scanError != null) throw new IllegalStateException("Chunk scan failed", scanError);
            ready = true;
        }

        private void startScan(Chunk chunk) {
            if (minY > maxY) {
                scanDone = true;
                return;
            }
            ChunkSnapshot snapshot = snapshotSupported ? captureSnapshot(chunk) : null;
            if (snapshot == null) {
                snapshotSupported = false;
                syncScan = true;
                syncX = minX;
                syncY = minY;
                syncZ = minZ;
                return;
            }
            Bukkit.getScheduler().runTaskAsynchronously(ZonePractice.getInstance(), () -> {
                try {
                    scan(snapshot);
                } catch (Throwable t) {
                    scanError = t;
                } finally {
                    scanDone = true;
                }
            });
        }

        @Nullable
        private ChunkSnapshot captureSnapshot(Chunk chunk) {
            try {
                ChunkSnapshot snapshot = chunk.getChunkSnapshot(false, true, false);
                // MockBukkit's snapshot throws or returns null here.
                snapshot.isSectionEmpty(0);
                return snapshot.getBlockData(0, minY, 0) == null ? null : snapshot;
            } catch (RuntimeException | AbstractMethodError e) {
                return null;
            }
        }

        // Bottom-up, so gravity and attached blocks stay stable when pasted.
        private void scan(ChunkSnapshot snapshot) {
            int worldMinY = world.getMinHeight();
            for (int y = minY; y <= maxY; y++) {
                int section = (y - worldMinY) >> 4;
                if (snapshot.isSectionEmpty(section)) {
                    y = worldMinY + (section << 4) + 15;
                    continue;
                }
                for (int x = minX; x <= maxX; x++) {
                    for (int z = minZ; z <= maxZ; z++) {
                        BlockData data = snapshot.getBlockData(x & 15, y, z & 15);
                        if (data.getMaterial().isAir()) continue;
                        blocks.add(new ScannedBlock(x, y, z, data, snapshot.getBiome(x & 15, y, z & 15)));
                    }
                }
            }
        }

        private void scanStep(long tickStart) {
            for (int checks = 0; syncY <= maxY && checks < PermanentConfig.ARENA_COPY_MAX_CHECKS; checks++) {
                if (checks >= MIN_OPS_PER_TICK && !withinBudget(tickStart)) return;
                Block block = world.getBlockAt(syncX, syncY, syncZ);
                if (!block.getType().isAir())
                    blocks.add(new ScannedBlock(
                            syncX, syncY, syncZ, block.getBlockData().clone(), null));
                if (++syncX > maxX) {
                    syncX = minX;
                    if (++syncZ > maxZ) {
                        syncZ = minZ;
                        syncY++;
                    }
                }
            }
            if (syncY > maxY) scanDone = true;
        }

        private int size() {
            return blocks.size() + blockEntities.size();
        }

        private boolean hasNext() {
            return next < size();
        }

        private void visitNext() {
            int index = next++;
            if (index < blocks.size()) visit(blocks.get(index));
            else visitBlockEntity(blockEntities.get(index - blocks.size()));
        }

        private double progress() {
            return !ready || size() == 0 ? 0.0 : (double) next / size();
        }
    }
}
