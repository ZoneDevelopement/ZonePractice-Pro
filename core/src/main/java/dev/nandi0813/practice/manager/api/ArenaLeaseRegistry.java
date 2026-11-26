package dev.nandi0813.practice.manager.api;

import dev.nandi0813.api.Interface.ArenaLease;
import dev.nandi0813.practice.manager.arena.ArenaManager;
import dev.nandi0813.practice.manager.arena.arenas.Arena;
import dev.nandi0813.practice.manager.arena.arenas.interfaces.NormalArena;
import dev.nandi0813.practice.manager.bot.BotIdentity;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.bukkit.World;
import org.bukkit.plugin.Plugin;
import org.bukkit.util.BoundingBox;

public final class ArenaLeaseRegistry {

    private static final ArenaLeaseRegistry INSTANCE = new ArenaLeaseRegistry();

    public static ArenaLeaseRegistry getInstance() {
        return INSTANCE;
    }

    private final Map<UUID, Lease> leases = new HashMap<>();

    private ArenaLeaseRegistry() {}

    public ArenaLease lease(Plugin owner, String arenaName) {
        BotIdentity.requireMainThread();
        if (owner == null || arenaName == null) return null;
        Arena arena = ArenaManager.getInstance().getNormalArena(arenaName);
        if (arena == null) return null;
        NormalArena target = arena.getAvailableArena();
        if (target == null) return null;
        UUID session = UUID.randomUUID();
        if (!ArenaManager.getInstance().tryAcquireBotArena(target, session)) return null;
        Lease lease = new Lease(owner, session, target, arena.getName());
        leases.put(session, lease);
        return lease;
    }

    public void unregisterAll(Plugin owner) {
        for (Lease lease : List.copyOf(leases.values())) if (lease.owner.equals(owner)) lease.release();
    }

    private final class Lease implements ArenaLease {

        private final Plugin owner;
        private final UUID session;
        private final NormalArena target;
        private final String originalName;
        private boolean active = true;

        private Lease(Plugin owner, UUID session, NormalArena target, String originalName) {
            this.owner = owner;
            this.session = session;
            this.target = target;
            this.originalName = originalName;
        }

        @Override
        public String getArenaName() {
            return target.getName();
        }

        @Override
        public String getOriginalArenaName() {
            return originalName;
        }

        @Override
        public World getWorld() {
            return target.getCuboid().getWorld();
        }

        @Override
        public BoundingBox getBounds() {
            return target.getCuboid().toBoundingBox();
        }

        @Override
        public boolean isBuild() {
            return ArenaManager.isExclusive(target);
        }

        @Override
        public boolean isActive() {
            return active;
        }

        @Override
        public void release() {
            BotIdentity.requireMainThread();
            if (!active) return;
            active = false;
            ArenaManager.getInstance().releaseBotArena(target, session);
            leases.remove(session);
        }
    }
}
