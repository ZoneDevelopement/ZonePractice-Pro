package dev.nandi0813.practice.util;

import dev.nandi0813.practice.ZonePractice;
import lombok.Getter;
import org.bukkit.Bukkit;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Utility for detecting the running Bukkit/MC version.
 * Replaces the previous empty-enum pattern with a normal utility class.
 */
public final class VersionChecker {

    private VersionChecker() {}

    private static volatile BukkitVersion bukkitVersion;

    // Matches strings like "(MC: 1.8.8)" or "(MC: 1.21)"
    private static final Pattern MC_VERSION_PATTERN = Pattern.compile("\\(MC: ([0-9]+\\.[0-9]+(?:\\.[0-9]+)?)\\)");

    /**
     * Returns the detected BukkitVersion for the running server.
     * The result is cached after the first detection.
     */
    public static BukkitVersion getBukkitVersion() {
        if (bukkitVersion == null) {
            synchronized (VersionChecker.class) {
                if (bukkitVersion == null) {
                    final String versionString = Bukkit.getVersion();
                    final String mcVersion = extractMcVersion(versionString);

                    if (mcVersion == null) {
                        ZonePractice.getInstance().getLogger().warning("Could not extract MC version from: " + versionString);
                        bukkitVersion = null;
                        return null;
                    }

                    if (mcVersion.startsWith("1.21")) {
                        bukkitVersion = BukkitVersion.v1_21_R3;
                    }
                    else if (mcVersion.startsWith("26.1")) {
                        bukkitVersion = BukkitVersion.v_26_1_R1;
                    }
                    else if (mcVersion.startsWith("26.2")) {
                        bukkitVersion = BukkitVersion.v_26_2_R1;
                    }
                    else if (mcVersion.startsWith("26.3")) {
                        bukkitVersion = BukkitVersion.v_26_3_R1;
                    }
                    else {
                        ZonePractice.getInstance().getLogger().warning("Unsupported MC version: " + mcVersion);
                        bukkitVersion = null;
                    }
                }
            }
        }
        return bukkitVersion;
    }

    public static boolean isAtLeast(BukkitVersion minimum) {
        BukkitVersion current = getBukkitVersion();
        return current != null && minimum != null && current.ordinal() >= minimum.ordinal();
    }

    private static String extractMcVersion(final String bukkitVersionString) {
        if (bukkitVersionString == null) return null;
        final Matcher m = MC_VERSION_PATTERN.matcher(bukkitVersionString);
        if (m.find()) return m.group(1);
        return null;
    }

    @Getter
    public enum BukkitVersion {
        v1_21_R3, // 1.21.11
        v_26_1_R1, // 26.1
        v_26_2_R1, // 26.2
        v_26_3_R1, // 26.3
    }

}
