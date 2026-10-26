package dev.nandi0813.practice.testkit;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;
import org.bukkit.Chunk;
import org.bukkit.Location;
import org.bukkit.WorldCreator;
import org.bukkit.entity.BlockDisplay;
import org.bukkit.entity.Entity;
import org.bukkit.event.entity.CreatureSpawnEvent;
import org.bukkit.plugin.Plugin;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.BlockDisplayMock;
import org.mockbukkit.mockbukkit.world.WorldMock;

public class TestWorld extends WorldMock {

    private final Set<Long> pluginTickets = new HashSet<>();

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
        return super.spawn(location, clazz, function, reason, randomizeData, callSpawnEvent);
    }

    // MockBukkit lacks async chunk loading; loading synchronously completes the future at once.
    @Override
    public CompletableFuture<Chunk> getChunkAtAsync(int x, int z, boolean gen, boolean urgent) {
        return CompletableFuture.completedFuture(getChunkAt(x, z));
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
}
