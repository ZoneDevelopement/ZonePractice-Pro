package dev.nandi0813.practice.testkit;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;
import org.bukkit.Chunk;
import org.bukkit.Location;
import org.bukkit.WorldCreator;
import org.bukkit.block.BlockState;
import org.bukkit.entity.BlockDisplay;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.event.entity.CreatureSpawnEvent;
import org.bukkit.plugin.Plugin;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.block.BlockMock;
import org.mockbukkit.mockbukkit.entity.BlockDisplayMock;
import org.mockbukkit.mockbukkit.entity.ItemDisplayMock;
import org.mockbukkit.mockbukkit.world.ChunkMock;
import org.mockbukkit.mockbukkit.world.Coordinate;
import org.mockbukkit.mockbukkit.world.WorldMock;

public class TestWorld extends WorldMock {

    private final Set<Long> pluginTickets = new HashSet<>();

    // Tests can hold async loads to check the loader's queue, then complete them in order.
    private boolean deferAsyncLoads;
    private final List<PendingLoad> pendingLoads = new ArrayList<>();

    public record PendingLoad(int x, int z, CompletableFuture<Chunk> future) {}

    public static final class TestBlockDisplay extends BlockDisplayMock {

        private boolean visibleByDefault = true;

        public TestBlockDisplay(ServerMock server, UUID uuid) {
            super(server, uuid);
        }

        // MockBukkit lacks display visibility, which gate animations set.
        @Override
        public void setVisibleByDefault(boolean visible) {
            visibleByDefault = visible;
        }

        public boolean isVisibleByDefault() {
            return visibleByDefault;
        }
    }

    public static final class TestItemDisplay extends ItemDisplayMock {

        private boolean visibleByDefault = true;
        private Display.Billboard billboard = Display.Billboard.FIXED;

        public TestItemDisplay(ServerMock server, UUID uuid) {
            super(server, uuid);
        }

        // MockBukkit lacks display visibility and billboard, which queue head icons set.
        @Override
        public void setVisibleByDefault(boolean visible) {
            visibleByDefault = visible;
        }

        public boolean isVisibleByDefault() {
            return visibleByDefault;
        }

        @Override
        public void setBillboard(Display.Billboard billboard) {
            this.billboard = billboard;
        }

        @Override
        public Display.Billboard getBillboard() {
            return billboard;
        }
    }

    public TestWorld(WorldCreator creator) {
        super(creator);
    }

    @Override
    public <T extends Entity> T spawn(
            Location location,
            Class<T> clazz,
            Consumer<? super T> function,
            CreatureSpawnEvent.SpawnReason reason,
            boolean randomizeData,
            boolean callSpawnEvent) {
        if (clazz == BlockDisplay.class)
            return clazz.cast(super.spawn(
                    location,
                    TestBlockDisplay.class,
                    entity -> {
                        if (function != null) function.accept(clazz.cast(entity));
                    },
                    reason,
                    randomizeData,
                    callSpawnEvent));
        if (clazz == ItemDisplay.class)
            return clazz.cast(super.spawn(
                    location,
                    TestItemDisplay.class,
                    entity -> {
                        if (function != null) function.accept(clazz.cast(entity));
                    },
                    reason,
                    randomizeData,
                    callSpawnEvent));
        return super.spawn(location, clazz, function, reason, randomizeData, callSpawnEvent);
    }

    // MockBukkit creates a new block on every lookup and never stores it, so setType would be lost; cache them here.
    private final Map<Coordinate, BlockMock> blocks = new HashMap<>();

    @Override
    public BlockMock getBlockAt(Coordinate coordinate) {
        return blocks.computeIfAbsent(coordinate, this::createBlock);
    }

    @Override
    public BlockMock createBlock(Coordinate coordinate) {
        return new TestBlock(new Location(this, coordinate.x, coordinate.y, coordinate.z));
    }

    private static final class TestChunk extends ChunkMock {

        private TestChunk(TestWorld world, int x, int z) {
            super(world, x, z);
        }

        // MockBukkit does not implement block entity lookups; tests that need them run on a real server (e2e).
        @Override
        public BlockState[] getTileEntities(boolean useSnapshot) {
            return new BlockState[0];
        }
    }

    @Override
    public ChunkMock getChunkAt(int x, int z) {
        super.getChunkAt(x, z); // marks the chunk as loaded
        return new TestChunk(this, x, z);
    }

    // MockBukkit lacks async chunk loading; loading synchronously completes the future at once.
    @Override
    public CompletableFuture<Chunk> getChunkAtAsync(int x, int z, boolean gen, boolean urgent) {
        if (deferAsyncLoads) {
            CompletableFuture<Chunk> future = new CompletableFuture<>();
            pendingLoads.add(new PendingLoad(x, z, future));
            return future;
        }
        return CompletableFuture.completedFuture(getChunkAt(x, z));
    }

    public void setDeferAsyncLoads(boolean defer) {
        deferAsyncLoads = defer;
    }

    public List<PendingLoad> getPendingLoads() {
        return List.copyOf(pendingLoads);
    }

    public void completeNextAsyncLoad() {
        PendingLoad load = pendingLoads.removeFirst();
        load.future().complete(getChunkAt(load.x(), load.z()));
    }

    public void completeAsyncLoads() {
        while (!pendingLoads.isEmpty()) completeNextAsyncLoad();
    }

    public void failNextAsyncLoad() {
        PendingLoad load = pendingLoads.removeFirst();
        load.future().completeExceptionally(new IllegalStateException("test load failure"));
    }

    // Tickets are recorded so tests can assert which chunks arenas and rollbacks keep loaded.
    @Override
    public boolean addPluginChunkTicket(int x, int z, Plugin plugin) {
        pluginTickets.add(((long) x << 32) | (z & 0xFFFFFFFFL));
        return true;
    }

    @Override
    public boolean removePluginChunkTicket(int x, int z, Plugin plugin) {
        pluginTickets.remove(((long) x << 32) | (z & 0xFFFFFFFFL));
        return true;
    }

    @Override
    public void removePluginChunkTickets(Plugin plugin) {
        pluginTickets.clear();
    }

    public boolean hasPluginTicket(int x, int z) {
        return pluginTickets.contains(((long) x << 32) | (z & 0xFFFFFFFFL));
    }

    // MockBukkit does not implement per-world distances.
    private int viewDistance = 10;
    private int simulationDistance = 10;

    @Override
    public void setViewDistance(int distance) {
        viewDistance = distance;
    }

    @Override
    public int getViewDistance() {
        return viewDistance;
    }

    @Override
    public void setSimulationDistance(int distance) {
        simulationDistance = distance;
    }

    @Override
    public int getSimulationDistance() {
        return simulationDistance;
    }
}
