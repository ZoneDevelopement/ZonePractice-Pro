package dev.nandi0813.practice.manager.arena.arenas.interfaces;

import dev.nandi0813.practice.manager.arena.ArenaManager;
import dev.nandi0813.practice.manager.arena.util.ArenaChunkTickets;
import dev.nandi0813.practice.manager.backend.ConfigManager;
import dev.nandi0813.practice.util.Common;
import dev.nandi0813.practice.util.Cuboid;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.Setter;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Player;

@Getter
public abstract class BasicArena {

    protected final String name;

    // Chunks held by loadSpawnChunks(), released by releaseSpawnChunks().
    @Getter(AccessLevel.NONE)
    private final Set<Long> spawnChunkKeys = new HashSet<>();

    @Getter(AccessLevel.NONE)
    private World spawnChunkWorld;

    @Setter
    protected Location corner1;

    @Setter
    protected Location corner2;

    @Setter
    protected Cuboid cuboid;

    @Setter
    protected Location position1;

    @Setter
    protected Location position2;

    @Setter
    protected List<Location> ffaPositions = new ArrayList<>();

    @Setter
    protected Location spectatorPosition;

    @Setter
    protected boolean buildMax = false;

    @Setter
    protected int buildMaxValue = ConfigManager.getInt("MATCH-SETTINGS.BUILD-LIMIT-DEFAULT");

    @Setter
    protected boolean deadZone = false;

    @Setter
    protected int deadZoneValue = 0;

    @Setter
    protected boolean available = true;

    protected BasicArena(String name) {
        this.name = name;
    }

    public void createCuboid() {
        if (corner1 != null && corner2 != null) {
            cuboid = new Cuboid(corner1, corner2);
            ArenaManager.getInstance().getArenaCuboids().put(cuboid, this);
        }
    }

    public Location getAvailableLocation() {
        if (position1 != null) return position1;
        if (position2 != null) return position2;
        if (!ffaPositions.isEmpty()) return ffaPositions.stream().findAny().get();
        if (corner1 != null) return corner1;
        if (corner2 != null) return corner2;
        return null;
    }

    public List<Location> getStandingLocations() {
        List<Location> locations = new ArrayList<>();
        if (position1 != null) locations.add(position1);
        if (position2 != null) locations.add(position2);
        locations.addAll(ffaPositions);
        return locations;
    }

    /** Where players and spectators are sent back inside the arena. Falls back to just above the region centre. */
    public Location getSpectatorLocation() {
        if (spectatorPosition != null) return spectatorPosition.clone();
        return cuboid.getCenter().add(0, 1, 0);
    }

    /** Spawn chunks stay loaded so teleports and bot spawn checks never load chunks on the main thread; the rest of the arena loads on demand. */
    public void loadSpawnChunks() {
        releaseSpawnChunks();
        if (cuboid == null || cuboid.getWorld() == null) return;

        World world = cuboid.getWorld();
        List<Location> locations = new ArrayList<>(getStandingLocations());
        locations.add(getSpectatorLocation());
        for (Location location : locations) {
            if (location == null || location.getWorld() != world) continue;
            int cx = location.getBlockX() >> 4;
            int cz = location.getBlockZ() >> 4;
            if (spawnChunkKeys.add(ArenaChunkTickets.key(cx, cz))) ArenaChunkTickets.acquire(world, cx, cz);
        }
        if (!spawnChunkKeys.isEmpty()) spawnChunkWorld = world;
    }

    /** Releases the spawn chunks held by loadSpawnChunks(). */
    public void releaseSpawnChunks() {
        if (spawnChunkWorld != null) {
            for (long key : spawnChunkKeys) ArenaChunkTickets.release(spawnChunkWorld, (int) (key >> 32), (int) key);
        }
        spawnChunkKeys.clear();
        spawnChunkWorld = null;
    }

    public boolean teleport(Player player) {
        Location location = getAvailableLocation();
        if (location == null) {
            Common.sendLang(player, "ARENA.NO-AVAILABLE-LOCATION");
            return false;
        }

        player.setGameMode(GameMode.CREATIVE);
        player.setAllowFlight(true);
        player.setFlying(true);
        player.teleport(location);
        player.closeInventory();

        return true;
    }
}
