package dev.nandi0813.practice.manager.arena.util;

import dev.nandi0813.practice.manager.arena.ArenaManager;
import dev.nandi0813.practice.manager.fight.event.EventManager;
import dev.nandi0813.practice.manager.fight.event.interfaces.EventData;
import dev.nandi0813.practice.manager.server.ServerManager;
import dev.nandi0813.practice.util.Common;
import dev.nandi0813.practice.util.Cuboid;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.HashSet;
import java.util.Set;
import lombok.Getter;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;

public enum ArenaWorldUtil {
    ;

    private static final String COPY_SUFFIX = "_copy";
    // Marks worlds created for copies, so a server's own <world>_copy world is never reused.
    private static final String COPY_MARKER = "zonepractice-copy-world";

    @Getter
    public static World arenasWorld = Bukkit.getWorld("arenas");

    @Getter
    public static World arenasCopyWorld = Bukkit.getWorld("arenas_copy");

    private static final Set<World> copyWorlds = new HashSet<>();

    public static void createArenaWorld() {
        if (arenasWorld == null) arenasWorld = ArenaUtil.createEmptyWorld("arenas");
        if (arenasCopyWorld == null) arenasCopyWorld = ArenaUtil.createEmptyWorld("arenas_copy");

        // Applied to existing worlds too, so servers created before a gamerule change pick it up.
        if (arenasWorld != null) ArenaUtil.setGamerules(arenasWorld);
        if (arenasCopyWorld != null) ArenaUtil.setGamerules(arenasCopyWorld);

        copyWorlds.add(arenasCopyWorld);
        loadCopyWorlds();
    }

    private static void loadCopyWorlds() {
        loadCopyWorldsFrom(Bukkit.getWorldContainer());
        // Paper 26.x keeps plugin-created worlds under the main world's dimensions folder.
        File dimensions = dimensionsFolder();
        if (dimensions.isDirectory()) loadCopyWorldsFrom(dimensions);
    }

    private static void loadCopyWorldsFrom(File dir) {
        File[] folders = dir.listFiles(File::isDirectory);
        if (folders == null) return;

        for (File folder : folders) {
            File marker = new File(folder, COPY_MARKER);
            if (!marker.isFile()) continue;

            World world = Bukkit.getWorld(folder.getName());
            if (world == null) world = ArenaUtil.createEmptyWorld(folder.getName(), readEnvironment(marker));
            ArenaUtil.setGamerules(world);
            copyWorlds.add(world);
        }
    }

    private static File dimensionsFolder() {
        return new File(ArenaUtil.worldFolder(Bukkit.getWorlds().getFirst()), "dimensions/minecraft");
    }

    // The marker holds the copy world's dimension; empty or unreadable means NORMAL.
    private static World.Environment readEnvironment(File marker) {
        try {
            return World.Environment.valueOf(Files.readString(marker.toPath()).trim());
        } catch (IOException | IllegalArgumentException e) {
            return World.Environment.NORMAL;
        }
    }

    /** Returns the copy world for sourceWorld, creating it if needed, or null if a non-copy world has its name. */
    public static World getCopyWorld(World sourceWorld) {
        if (sourceWorld.equals(arenasWorld)) return arenasCopyWorld;

        String name = sourceWorld.getName() + COPY_SUFFIX;
        World world = Bukkit.getWorld(name);
        if (world != null) return copyWorlds.contains(world) ? world : null;

        File folder = new File(Bukkit.getWorldContainer(), name);
        if (folder.exists() && !new File(folder, COPY_MARKER).isFile()) return null;
        File dimensionFolder = new File(dimensionsFolder(), name);
        if (dimensionFolder.exists() && !new File(dimensionFolder, COPY_MARKER).isFile()) return null;

        world = ArenaUtil.createEmptyWorld(name, sourceWorld.getEnvironment());
        ArenaUtil.setGamerules(world);
        try {
            Files.writeString(
                    new File(world.getWorldFolder(), COPY_MARKER).toPath(),
                    sourceWorld.getEnvironment().name());
        } catch (IOException e) {
            Common.sendConsoleMMMessage("<red>Could not mark " + name + " as an arena copy world: " + e.getMessage());
        }
        copyWorlds.add(world);
        return world;
    }

    public static boolean isCopyWorld(World world) {
        return copyWorlds.contains(world);
    }

    /** The arenas world and every copy world that exists. */
    public static Set<World> pluginWorlds() {
        Set<World> worlds = new HashSet<>(copyWorlds);
        if (arenasWorld != null) worlds.add(arenasWorld);
        if (arenasCopyWorld != null) worlds.add(arenasCopyWorld);
        return worlds;
    }

    /** Arenas and event maps can be built in any world except the lobby world and copy worlds. */
    public static boolean isValidSourceWorld(World world) {
        Location lobby = ServerManager.getLobby();
        return !isCopyWorld(world) && (lobby == null || !world.equals(lobby.getWorld()));
    }

    /** True for the arenas world, copy worlds, and any world that holds an arena or an event map. */
    public static boolean isArenaWorld(World world) {
        if (world.equals(arenasWorld) || isCopyWorld(world)) return true;

        for (Cuboid cuboid : ArenaManager.getInstance().getArenaCuboids().keySet())
            if (world.equals(cuboid.getWorld())) return true;

        for (EventData eventData : EventManager.getInstance().getEventData().values())
            if (eventData.getCuboid() != null
                    && world.equals(eventData.getCuboid().getWorld())) return true;

        return false;
    }
}
