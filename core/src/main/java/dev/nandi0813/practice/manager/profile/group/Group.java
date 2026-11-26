package dev.nandi0813.practice.manager.profile.group;

import dev.nandi0813.practice.manager.backend.LanguageManager;
import java.util.List;
import lombok.Getter;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.permissions.Permission;
import org.bukkit.permissions.PermissionDefault;

@Getter
public class Group {

    /** Daily limit value (groups.yml, PARTY.BROADCAST-TIMES) that never runs out. */
    public static final int UNLIMITED = -1;

    private final String name;
    private final String displayName;
    private final int weight;
    private final String permission;

    private final int unrankedLimit;
    private final int rankedLimit;
    private final int eventStartLimit;
    private final int partyBroadcastLimit;
    private final int partyMemberLimit;

    private final int customKitLimit;
    private final int modifiableKitLimit;

    // Nametag stuff
    private final String prefixTemplate;
    private final Component prefix;
    private final String nameTemplate;
    private final Component nameFormat;
    private final String suffixTemplate;
    private final Component suffix;
    private final int sortPriority;

    private final String chatFormat;

    // Set up in the sidebar.yml file
    private final List<Component> sidebarExtension;
    private final List<String> sidebarExtensionRaw;

    public Group(
            String name,
            String displayName,
            int weight,
            int unrankedLimit,
            int rankedLimit,
            int eventStartLimit,
            int partyBroadcastLimit,
            int partyMemberLimit,
            int customKitLimit,
            int modifiableKitLimit,
            String prefixTemplate,
            Component prefix,
            String nameTemplate,
            Component nameFormat,
            String suffixTemplate,
            Component suffix,
            int sortPriority,
            String chatFormat,
            List<Component> sidebarExtension,
            List<String> sidebarExtensionRaw) {
        this.name = name;
        this.displayName = displayName;

        this.weight = weight;
        this.permission = "zpp.group." + name.toLowerCase();
        this.registerPermission();

        this.unrankedLimit = unrankedLimit;
        this.rankedLimit = rankedLimit;
        this.eventStartLimit = eventStartLimit;
        this.partyBroadcastLimit = partyBroadcastLimit;
        this.partyMemberLimit = partyMemberLimit;

        if (customKitLimit < 0 || customKitLimit > 5) {
            this.customKitLimit = 0;
        } else {
            this.customKitLimit = customKitLimit;
        }

        if (modifiableKitLimit < 0 || modifiableKitLimit > 4) {
            this.modifiableKitLimit = 0;
        } else {
            this.modifiableKitLimit = modifiableKitLimit;
        }

        this.prefixTemplate = prefixTemplate;
        this.prefix = prefix;
        this.nameTemplate = nameTemplate;
        this.nameFormat = nameFormat;
        this.suffixTemplate = suffixTemplate;
        this.suffix = suffix;
        this.sortPriority = sortPriority;

        this.chatFormat = chatFormat;

        this.sidebarExtension = sidebarExtension;
        this.sidebarExtensionRaw = sidebarExtensionRaw;
    }

    /** True while a daily counter still allows the action; any negative value is unlimited. */
    public static boolean hasLeft(int left) {
        return left != 0;
    }

    /** The counter after one use; unlimited stays unlimited, never goes below 0. */
    public static int consume(int left) {
        return left > 0 ? left - 1 : left;
    }

    /** Adds extra uses; unlimited stays unlimited. */
    public static int add(int left, int extra) {
        return left < 0 ? left : left + extra;
    }

    public static String format(int value) {
        return value < 0 ? LanguageManager.getString("UNLIMITED") : String.valueOf(value);
    }

    public void registerPermission() {
        Permission perm = new Permission(
                this.permission,
                LanguageManager.getString("PROFILE.GROUP-PERMISSION-NAME").replace("%group%", name),
                PermissionDefault.FALSE);
        Bukkit.getPluginManager().addPermission(perm);
    }
}
