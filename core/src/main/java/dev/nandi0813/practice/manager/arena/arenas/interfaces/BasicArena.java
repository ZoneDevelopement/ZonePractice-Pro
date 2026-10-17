package dev.nandi0813.practice.manager.arena.arenas.interfaces;

import dev.nandi0813.practice.ZonePractice;
import dev.nandi0813.practice.manager.arena.ArenaManager;
import dev.nandi0813.practice.manager.arena.util.ArenaUtil;
import dev.nandi0813.practice.manager.backend.ConfigManager;
import dev.nandi0813.practice.util.Common;
import dev.nandi0813.practice.util.Cuboid;
import java.util.ArrayList;
import java.util.List;
import lombok.Getter;
import lombok.Setter;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.entity.Player;

@Getter
public abstract class BasicArena {

    protected final String name;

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

    public void loadChunks() {
        if (this.cuboid != null) {
            Bukkit.getScheduler().runTask(ZonePractice.getInstance(), () -> {
                ArenaUtil.loadArenaChunks(this);
            });
        }
    }
}
