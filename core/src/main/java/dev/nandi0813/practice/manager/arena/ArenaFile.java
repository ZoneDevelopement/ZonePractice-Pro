package dev.nandi0813.practice.manager.arena;

import dev.nandi0813.practice.manager.arena.arenas.interfaces.DisplayArena;
import dev.nandi0813.practice.manager.backend.ConfigFile;
import dev.nandi0813.practice.util.Common;
import java.io.IOException;
import java.nio.file.Files;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import lombok.Getter;
import org.bukkit.Bukkit;

public class ArenaFile extends ConfigFile {

    private static final Pattern WORLD_LINE = Pattern.compile("^\\s*world:\\s*['\"]?([^'\"\\s#]+)['\"]?\\s*$");

    // Worlds named in the file that aren't loaded. While any exist the file is never rewritten, so a missing world
    // can't wipe the arena's locations.
    @Getter
    private final Set<String> missingWorlds;

    public ArenaFile(DisplayArena arena) {
        super("/arenas/", arena.getName().toLowerCase());

        boolean existed = file.exists();
        if (!existed) super.saveFile();
        reloadFile();

        Set<String> missing = new LinkedHashSet<>();
        if (existed) {
            try {
                for (String line : Files.readAllLines(file.toPath())) {
                    Matcher matcher = WORLD_LINE.matcher(line);
                    if (matcher.matches() && Bukkit.getWorld(matcher.group(1)) == null) missing.add(matcher.group(1));
                }
            } catch (IOException ignored) {
            }
        }

        if (!missing.isEmpty()) {
            Common.sendConsoleMMMessage(
                    "<red>Arena " + arena.getName() + " uses world(s) " + String.join(", ", missing)
                            + " that are not loaded. Its file is kept unchanged and it stays disabled until the world loads before ZonePractice and the server restarts.");
        }
        missingWorlds = Set.copyOf(missing);
    }

    @Override
    public void saveFile() {
        if (missingWorlds != null && !missingWorlds.isEmpty()) return;
        super.saveFile();
    }

    @Override
    public void setData() {}

    @Override
    public void getData() {}
}
