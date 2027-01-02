package dev.nandi0813.practice.manager.profile;

import dev.nandi0813.api.Event.NewPlayerJoin;
import dev.nandi0813.practice.ZonePractice;
import dev.nandi0813.practice.manager.backend.MysqlManager;
import dev.nandi0813.practice.manager.bot.BotIdentity;
import dev.nandi0813.practice.manager.division.DivisionManager;
import dev.nandi0813.practice.manager.gui.guis.profile.ProfileSettingsGui;
import dev.nandi0813.practice.manager.leaderboard.Leaderboard;
import dev.nandi0813.practice.manager.leaderboard.LeaderboardManager;
import dev.nandi0813.practice.util.Common;
import dev.nandi0813.practice.util.StartUpCallback;
import java.io.File;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import lombok.Getter;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;

public class ProfileManager {

    private static ProfileManager instance;

    public static ProfileManager getInstance() {
        if (instance == null) instance = new ProfileManager();
        return instance;
    }

    private ProfileManager() {}

    @Getter
    private final Map<Player, UUID> uuids = new ConcurrentHashMap<>();

    @Getter
    private final Map<UUID, Profile> profiles = new ConcurrentHashMap<>();

    private final File folder = new File(ZonePractice.getInstance().getDataFolder() + "/profiles");

    public Profile getProfile(UUID uuid) {
        if (uuid == null || BotIdentity.isManaged(uuid)) {
            return null;
        }

        Profile cached = profiles.get(uuid);
        if (cached != null) {
            return cached;
        }

        return loadProfileIfExists(uuid, Bukkit.getOfflinePlayer(uuid));
    }

    public Profile getProfile(Player player) {
        if (player == null) {
            return null;
        }
        UUID uuid = player.getUniqueId();
        if (BotIdentity.isManaged(uuid)) {
            return null;
        }
        uuids.put(player, uuid);
        Profile profile = profiles.get(uuid);
        if (profile == null) {
            profile = loadProfileIfExists(uuid, player);
        }
        return profile;
    }

    public Profile getProfile(OfflinePlayer player) {
        if (player == null) return null;

        UUID uuid = player.getUniqueId();
        if (BotIdentity.isManaged(uuid)) {
            return null;
        }
        Profile profile = profiles.get(uuid);
        if (profile != null) {
            return profile;
        }

        return loadProfileIfExists(uuid, player);
    }

    public Profile getProfile(Entity entity) {
        if (entity == null) return null;
        if (entity instanceof Player) return getProfile((Player) entity);
        return null;
    }

    public Profile newProfile(Player player, UUID uuid) {
        if (BotIdentity.isManaged(uuid) || (player != null && BotIdentity.isManaged(player.getUniqueId()))) {
            throw new IllegalArgumentException("Managed bot identities cannot have profiles");
        }

        Profile profile = new Profile(uuid);

        profile.getFile().setDefaultData();
        profile.load();

        profiles.put(uuid, profile);
        loadProfileInfo(profile);

        Bukkit.getScheduler()
                .runTaskLater(
                        ZonePractice.getInstance(),
                        () -> Bukkit.getPluginManager().callEvent(new NewPlayerJoin(player)),
                        20L * 2);

        return profile;
    }

    public void loadProfiles(final StartUpCallback callback) {
        Bukkit.getScheduler().runTaskAsynchronously(ZonePractice.getInstance(), () -> {
            // 1. Load YAML profiles: settings, kits, cosmetics, timestamps
            loadProfilesFromDisk();

            // 2. Load MySQL stats: elo, wins, losses per ladder
            Collection<Profile> loadedProfiles = profiles.values();
            MysqlManager.loadProfilesAsync(loadedProfiles).whenComplete((ignored, throwable) -> {
                if (throwable != null) {
                    Common.sendConsoleMMMessage("<red>Error: " + throwable.getMessage());
                }
                Bukkit.getScheduler().runTask(ZonePractice.getInstance(), callback::onLoadingDone);
            });
        });
    }

    /** Iterates all .yml files in /profiles/ and loads each into the cache. */
    private void loadProfilesFromDisk() {
        if (!folder.exists() && !folder.mkdirs()) {
            Common.sendConsoleMMMessage("<red>Error: Could not create profiles folder.");
        }

        if (!folder.isDirectory()) return;

        File[] files = folder.listFiles();
        if (files == null) return;

        for (File profileFile : files) {
            if (!profileFile.isFile() || !profileFile.getName().endsWith(".yml")) continue;

            UUID uuid = parseUuidFromFilename(profileFile.getName());
            if (uuid == null || BotIdentity.isManaged(uuid)) continue;

            OfflinePlayer offlinePlayer = Bukkit.getOfflinePlayer(uuid);
            Profile profile = new Profile(uuid, offlinePlayer);
            profile.load();
            profile.getStats().setDivision(DivisionManager.getInstance().getDivision(profile));
            profiles.put(uuid, profile);
        }
    }

    private UUID parseUuidFromFilename(String filename) {
        String uuidString = filename.substring(0, filename.length() - 4);
        try {
            return UUID.fromString(uuidString);
        } catch (IllegalArgumentException ignored) {
            Common.sendConsoleMMMessage("<yellow>Warning: Skipping corrupted profile file <white>" + filename
                    + "<yellow> (invalid uuid in filename)");
            return null;
        }
    }

    public void loadAllProfileInformations() {
        Bukkit.getScheduler().runTask(ZonePractice.getInstance(), () -> {
            for (Player online : Bukkit.getOnlinePlayers()) {
                Profile profile = getProfile(online);
                if (profile != null) {
                    loadProfileInfo(profile);
                }
            }
        });
    }

    public void loadProfileInfo(Profile profile) {
        if (profile == null) {
            return;
        }

        profile.getStats().setDivision(DivisionManager.getInstance().getDivision(profile));

        Player online = profile.getOnlinePlayer();
        if (online != null && online.isOnline() && profile.getSettingsGui() == null) {
            profile.setSettingsGui(new ProfileSettingsGui(profile));
        }
    }

    public void saveProfiles() {
        // Iterate over a stable snapshot to avoid ConcurrentModificationException
        // when autosave overlaps joins/quits/profile updates.
        for (Profile profile : new ArrayList<>(profiles.values())) {
            if (profile != null) {
                profile.save();
            }
        }
    }

    public void demoteOfflineProfile(UUID uuid) {
        if (uuid == null || BotIdentity.isManaged(uuid)) {
            return;
        }

        Player online = Bukkit.getPlayer(uuid);
        if (online != null && online.isOnline()) {
            return;
        }

        Profile profile = profiles.get(uuid);
        if (profile == null) {
            return;
        }

        profile.save();
        profile.onQuit();
        for (Leaderboard leaderboard : LeaderboardManager.getInstance().getLeaderboards())
            leaderboard.releasePlayer(profile.getPlayer());
        MysqlManager.saveProfileAsync(profile);
    }

    public void clearPlayerReference(Player player) {
        if (player == null) {
            return;
        }

        uuids.remove(player);
    }

    private Profile loadProfileIfExists(UUID uuid, OfflinePlayer offlinePlayer) {
        if (BotIdentity.isManaged(uuid)) {
            return null;
        }

        File profileFile = new File(folder, uuid.toString().toLowerCase() + ".yml");
        if (!profileFile.exists()) {
            return null;
        }

        return profiles.computeIfAbsent(uuid, id -> {
            Profile loaded = new Profile(id, offlinePlayer);
            loaded.load();
            loaded.getStats().setDivision(DivisionManager.getInstance().getDivision(loaded));
            return loaded;
        });
    }
}
