package dev.nandi0813.practice.util;

import dev.nandi0813.practice.ZonePractice;
import dev.nandi0813.practice.manager.backend.ConfigManager;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URI;
import java.net.URL;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Level;
import lombok.Getter;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.json.JSONArray;
import org.json.JSONObject;

/**
 * Checks for new plugin releases via the Modrinth API and notifies
 * operators / players who hold the {@code zpp.update.notify} permission.
 *
 * <p>The check runs asynchronously so it never blocks the main thread.
 * Results are cached for the lifetime of the server session.
 */
public final class UpdateChecker {

    private UpdateChecker() {}

    /** Permission required to receive the update notification on join. */
    public static final String NOTIFY_PERMISSION = "zpp.update.notify";

    private static final String API_URL = "https://api.modrinth.com/v2/project/WzNxcZw4/version";

    // ------------------------------------------------------------------ state

    @Getter
    private static volatile boolean checked = false;

    @Getter
    private static volatile boolean updateAvailable = false;

    @Getter
    private static volatile String latestVersion = null;

    @Getter
    private static volatile String currentVersion = null;

    @Getter
    private static volatile int versionsBehind = 0;

    @Getter
    private static volatile String releaseUrl = null;

    // ------------------------------------------------------------------ API

    /**
     * Runs the Modrinth API check on a new async thread. When the check is
     * complete, results are stored in the static fields above and the console
     * is notified automatically.
     *
     * @param plugin the owning plugin instance
     */
    public static void checkAsync(ZonePractice plugin) {
        if (!ConfigManager.getBoolean("UPDATE-CHECKER.ENABLED", true)) return;
        boolean includeDevBuilds = ConfigManager.getBoolean("UPDATE-CHECKER.INCLUDE-DEV-BUILDS", true);
        Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> {
            try {
                currentVersion = plugin.getDescription()
                        .getVersion()
                        .replace("-SNAPSHOT", "")
                        .replace("-snapshot", "")
                        .trim();

                if (currentVersion.endsWith("-local")) {
                    checked = true;
                    updateAvailable = false;
                    Common.sendConsoleMMMessage("<gray>[ZonePractice] <yellow>Local development build (<white>"
                            + currentVersion + "<yellow>), update check skipped.");
                    return;
                }

                List<String> releaseVersions = fetchReleaseVersions(includeDevBuilds);

                if (releaseVersions.isEmpty()) {
                    checked = true;
                    Common.sendConsoleMMMessage(
                            "<gray>[ZonePractice] <yellow>Could not retrieve any releases from Modrinth.");
                    return;
                }

                latestVersion = releaseVersions.get(0);
                releaseUrl = "https://modrinth.com/plugin/zonepractice-pro/versions";

                // Count how many published releases are "newer" than the running version.
                int behind = 0;
                for (String v : releaseVersions) {
                    if (isNewerThan(v, currentVersion)) {
                        behind++;
                    } else {
                        break; // releases are sorted newest-first
                    }
                }

                versionsBehind = behind;
                updateAvailable = behind > 0;
                checked = true;

                // Always log to console regardless of permission
                notifyConsole();

            } catch (Exception e) {
                checked = true;
                Common.sendConsoleMMMessage("<gray>[ZonePractice] <yellow>Update check failed: <red>" + e.getMessage());
                plugin.getLogger().log(Level.FINE, "[ZonePractice] Update check exception details:", e);
            }
        });
    }

    /**
     * Sends the update notification to a player if they have the
     * {@value #NOTIFY_PERMISSION} permission and an update is available.
     *
     * @param player the player to notify
     */
    public static void notifyPlayer(Player player) {
        if (!checked || !updateAvailable) return;
        if (!player.hasPermission(NOTIFY_PERMISSION)) return;

        sendUpdateLines(player);
    }

    // --------------------------------------------------------------- helpers

    private static void notifyConsole() {
        if (!updateAvailable) {
            Common.sendConsoleMMMessage("<gray>[ZonePractice] <green>You are running the latest version <white>("
                    + latestVersion + ")<green>.");
            return;
        }

        Common.sendConsoleMMMessage("<gray>[ZonePractice] <yellow>━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━");
        Common.sendConsoleMMMessage("<gray>[ZonePractice] <yellow>⚠ Update available for ZonePractice Pro!");
        Common.sendConsoleMMMessage("<gray>[ZonePractice] <gray>  Current version : <red>" + currentVersion);
        Common.sendConsoleMMMessage("<gray>[ZonePractice] <gray>  Latest version  : <green>" + latestVersion);

        if (versionsBehind > 1) {
            Common.sendConsoleMMMessage("<gray>[ZonePractice] <gray>  Versions behind : <gold>" + versionsBehind);
        }

        Common.sendConsoleMMMessage("<gray>[ZonePractice] <gray>  Download        : <aqua>" + releaseUrl);
        Common.sendConsoleMMMessage("<gray>[ZonePractice] <yellow>━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━");
    }

    private static void sendUpdateLines(Player player) {
        Common.sendMMMessage(player, "<yellow>━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━");
        Common.sendMMMessage(player, "<yellow>⚠ <gold><bold>ZonePractice Pro</bold> <yellow>update available!");
        Common.sendMMMessage(player, "<gray>  Current version : <red>" + currentVersion);
        Common.sendMMMessage(player, "<gray>  Latest version  : <green>" + latestVersion);

        if (versionsBehind > 1) {
            Common.sendMMMessage(player, "<gray>  Versions behind : <gold>" + versionsBehind);
        }

        Common.sendMMMessage(
                player,
                "<gray>  Download        : <aqua><click:open_url:'" + releaseUrl + "'>" + releaseUrl + "</click>");
        Common.sendMMMessage(player, "<yellow>━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━");
    }

    /**
     * Fetches stable release versions and, optionally, dev builds from Modrinth, newest-first.
     */
    private static List<String> fetchReleaseVersions(boolean includeDevBuilds) throws Exception {
        return parseReleaseVersions(fetchJsonArray(API_URL), includeDevBuilds);
    }

    static List<String> parseReleaseVersions(JSONArray releases, boolean includeDevBuilds) {
        List<String> versions = new ArrayList<>();
        for (int i = 0; i < releases.length(); i++) {
            JSONObject release = releases.getJSONObject(i);
            String versionType = release.optString("version_type", "");

            String version = release.optString("version_number", "").trim();
            if (version.startsWith("v") || version.startsWith("V")) {
                version = version.substring(1);
            }
            if (!"release".equals(versionType)
                    && !(includeDevBuilds && "beta".equals(versionType) && version.contains("-dev-"))) continue;
            if (!version.isBlank()) versions.add(version);
        }
        versions.sort((a, b) -> isNewerThan(a, b) ? -1 : isNewerThan(b, a) ? 1 : 0);
        return versions;
    }

    private static JSONArray fetchJsonArray(String endpoint) throws IOException {
        URL url = URI.create(endpoint).toURL();
        HttpURLConnection conn = (HttpURLConnection) url.openConnection();
        conn.setRequestMethod("GET");
        conn.setConnectTimeout(5_000);
        conn.setReadTimeout(5_000);
        conn.setRequestProperty("Accept", "application/json");
        conn.setRequestProperty(
                "User-Agent",
                "ZoneDevelopement/ZonePracticePro-UpdateChecker (https://modrinth.com/plugin/zonepractice-pro)");

        if (conn.getResponseCode() != 200) {
            conn.disconnect();
            return new JSONArray();
        }

        StringBuilder response = new StringBuilder();
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(conn.getInputStream()))) {
            String line;
            while ((line = reader.readLine()) != null) {
                response.append(line);
            }
        } finally {
            conn.disconnect();
        }

        return new JSONArray(response.toString());
    }

    /**
     * Returns {@code true} when {@code candidate} is numerically newer than {@code base}, including dev build counters.
     */
    static boolean isNewerThan(String candidate, String base) {
        int[] c = parseVersion(candidate);
        int[] b = parseVersion(base);

        for (int i = 0; i < Math.max(c.length, b.length); i++) {
            int cv = i < c.length ? c[i] : 0;
            int bv = i < b.length ? b[i] : 0;
            if (cv > bv) return true;
            if (cv < bv) return false;
        }
        return false; // equal
    }

    private static int[] parseVersion(String version) {
        String[] devParts = version.split("-dev-", 2);
        String[] parts = devParts[0].split("[.\\-]");
        int[] nums = new int[parts.length + 1];
        for (int i = 0; i < parts.length; i++) {
            try {
                nums[i] = Integer.parseInt(parts[i]);
            } catch (NumberFormatException e) {
                nums[i] = 0;
            }
        }
        if (devParts.length == 2) {
            try {
                nums[nums.length - 1] = Integer.parseInt(devParts[1].split("-", 2)[0]);
            } catch (NumberFormatException e) {
                nums[nums.length - 1] = 0;
            }
        }
        return nums;
    }
}
