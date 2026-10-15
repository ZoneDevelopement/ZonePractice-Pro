package dev.nandi0813.practice.manager.arena.gate;

import dev.nandi0813.practice.util.Cuboid;
import java.util.ArrayList;
import java.util.List;
import lombok.Getter;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.data.BlockData;
import org.bukkit.configuration.file.YamlConfiguration;

@Getter
public class Gate {

    public static final int MAX_VOLUME = 4096;

    private final World world;
    private final int minX, minY, minZ, maxX, maxY, maxZ;
    private final BlockData[] blocks;

    public Gate(World world, int minX, int minY, int minZ, int maxX, int maxY, int maxZ, BlockData[] blocks) {
        this.world = world;
        this.minX = minX;
        this.minY = minY;
        this.minZ = minZ;
        this.maxX = maxX;
        this.maxY = maxY;
        this.maxZ = maxZ;
        this.blocks = blocks;
    }

    public static long volume(Location a, Location b) {
        return (long) (Math.abs(a.getBlockX() - b.getBlockX()) + 1)
                * (Math.abs(a.getBlockY() - b.getBlockY()) + 1)
                * (Math.abs(a.getBlockZ() - b.getBlockZ()) + 1);
    }

    public static Gate capture(Location a, Location b) {
        World world = a.getWorld();
        int minX = Math.min(a.getBlockX(), b.getBlockX());
        int minY = Math.min(a.getBlockY(), b.getBlockY());
        int minZ = Math.min(a.getBlockZ(), b.getBlockZ());
        int maxX = Math.max(a.getBlockX(), b.getBlockX());
        int maxY = Math.max(a.getBlockY(), b.getBlockY());
        int maxZ = Math.max(a.getBlockZ(), b.getBlockZ());

        Gate gate = new Gate(
                world,
                minX,
                minY,
                minZ,
                maxX,
                maxY,
                maxZ,
                new BlockData[(maxX - minX + 1) * (maxY - minY + 1) * (maxZ - minZ + 1)]);
        for (int x = minX; x <= maxX; x++)
            for (int y = minY; y <= maxY; y++)
                for (int z = minZ; z <= maxZ; z++)
                    gate.blocks[gate.index(x, y, z)] =
                            world.getBlockAt(x, y, z).getBlockData().clone();
        return gate;
    }

    public static Gate load(YamlConfiguration config, String path) {
        if (!(config.get(path + "corner.1") instanceof Location a)
                || !(config.get(path + "corner.2") instanceof Location b)
                || a.getWorld() == null) return null;

        int minX = Math.min(a.getBlockX(), b.getBlockX());
        int minY = Math.min(a.getBlockY(), b.getBlockY());
        int minZ = Math.min(a.getBlockZ(), b.getBlockZ());
        int maxX = Math.max(a.getBlockX(), b.getBlockX());
        int maxY = Math.max(a.getBlockY(), b.getBlockY());
        int maxZ = Math.max(a.getBlockZ(), b.getBlockZ());

        List<String> data = config.getStringList(path + "blocks");
        Gate gate = new Gate(
                a.getWorld(),
                minX,
                minY,
                minZ,
                maxX,
                maxY,
                maxZ,
                new BlockData[(maxX - minX + 1) * (maxY - minY + 1) * (maxZ - minZ + 1)]);
        if (data.size() != gate.blocks.length) return null;

        try {
            for (int i = 0; i < data.size(); i++) gate.blocks[i] = Bukkit.createBlockData(data.get(i));
        } catch (IllegalArgumentException e) {
            return null;
        }
        return gate;
    }

    public void save(YamlConfiguration config, String path) {
        config.set(path + "corner.1", new Location(world, minX, minY, minZ));
        config.set(path + "corner.2", new Location(world, maxX, maxY, maxZ));

        List<String> data = new ArrayList<>(blocks.length);
        for (BlockData blockData : blocks) data.add(blockData.getAsString());
        config.set(path + "blocks", data);
    }

    public int getSizeX() {
        return maxX - minX + 1;
    }

    public int getSizeY() {
        return maxY - minY + 1;
    }

    public int getSizeZ() {
        return maxZ - minZ + 1;
    }

    private int index(int x, int y, int z) {
        return ((x - minX) * getSizeY() + (y - minY)) * getSizeZ() + (z - minZ);
    }

    /** Runs the consumer for every non-air block of the snapshot, with absolute coordinates. */
    public void forEachSolid(BlockConsumer consumer) {
        for (int x = minX; x <= maxX; x++)
            for (int y = minY; y <= maxY; y++)
                for (int z = minZ; z <= maxZ; z++) {
                    BlockData data = blocks[index(x, y, z)];
                    if (!data.getMaterial().isAir()) consumer.accept(x, y, z, data);
                }
    }

    public int getSolidCount() {
        int[] count = {0};
        forEachSolid((x, y, z, data) -> count[0]++);
        return count[0];
    }

    public boolean isSolidAt(int x, int y, int z) {
        if (x < minX || x > maxX || y < minY || y > maxY || z < minZ || z > maxZ) return false;
        return !blocks[index(x, y, z)].getMaterial().isAir();
    }

    public void placeBlocks() {
        forEachSolid((x, y, z, data) -> world.getBlockAt(x, y, z).setBlockData(data, false));
    }

    public void clearBlocks() {
        forEachSolid((x, y, z, data) -> world.getBlockAt(x, y, z).setType(Material.AIR, false));
    }

    public boolean contains(Location location) {
        return location.getWorld() != null
                && location.getWorld().equals(world)
                && location.getBlockX() >= minX
                && location.getBlockX() <= maxX
                && location.getBlockY() >= minY
                && location.getBlockY() <= maxY
                && location.getBlockZ() >= minZ
                && location.getBlockZ() <= maxZ;
    }

    public boolean overlaps(Gate other) {
        return world.equals(other.world)
                && minX <= other.maxX
                && maxX >= other.minX
                && minY <= other.maxY
                && maxY >= other.minY
                && minZ <= other.maxZ
                && maxZ >= other.minZ;
    }

    public boolean isInside(Cuboid cuboid) {
        return cuboid.contains(new Location(world, minX, minY, minZ))
                && cuboid.contains(new Location(world, maxX, maxY, maxZ));
    }

    public Location getCenter() {
        return new Location(world, (minX + maxX + 1) / 2.0, (minY + maxY + 1) / 2.0, (minZ + maxZ + 1) / 2.0);
    }

    public Gate translate(World newWorld, int dx, int dy, int dz) {
        return new Gate(newWorld, minX + dx, minY + dy, minZ + dz, maxX + dx, maxY + dy, maxZ + dz, blocks);
    }

    @FunctionalInterface
    public interface BlockConsumer {
        void accept(int x, int y, int z, BlockData data);
    }
}
