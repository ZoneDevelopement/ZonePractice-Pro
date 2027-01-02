package dev.nandi0813.practice.manager.gui.guis.profile;

import dev.nandi0813.practice.ZonePractice;
import dev.nandi0813.practice.manager.backend.ConfigManager;
import dev.nandi0813.practice.manager.backend.GUIFile;
import dev.nandi0813.practice.manager.backend.LanguageManager;
import dev.nandi0813.practice.manager.gui.GUI;
import dev.nandi0813.practice.manager.gui.GUIManager;
import dev.nandi0813.practice.manager.gui.GUIType;
import dev.nandi0813.practice.manager.profile.Profile;
import dev.nandi0813.practice.manager.profile.ProfileManager;
import dev.nandi0813.practice.manager.profile.enums.ProfilePrefixVisibility;
import dev.nandi0813.practice.manager.profile.enums.ProfileWorldTime;
import dev.nandi0813.practice.manager.sidebar.SidebarManager;
import dev.nandi0813.practice.util.Common;
import dev.nandi0813.practice.util.InventoryUtil;
import dev.nandi0813.practice.util.SoftDependUtil;
import dev.nandi0813.practice.util.StringUtil;
import dev.nandi0813.practice.util.cooldown.CooldownObject;
import dev.nandi0813.practice.util.cooldown.PlayerCooldown;
import dev.nandi0813.practice.util.entityhider.PlayerHider;
import dev.nandi0813.practice.util.playerutil.PlayerUtil;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.function.Predicate;
import lombok.Getter;
import me.clip.placeholderapi.PlaceholderAPI;
import org.bukkit.Bukkit;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.Nullable;

@Getter
public class ProfileSettingsGui extends GUI {

    // Ticks after a click, so the command of the other plugin has changed its setting.
    private static final long REFRESH_DELAY = 5;

    private final Profile profile;
    private final Map<Integer, CustomItem> customItems = new HashMap<>();
    private final Map<Integer, Setting> settingSlots = new HashMap<>();

    private record CustomItemState(
            ItemStack item, String permission, boolean console, String command, boolean closeOnClick) {}

    /** A plain button only has the enabled state and no placeholder. */
    private record CustomItem(
            CustomItemState enabled, CustomItemState disabled, String placeholder, String enabledValue) {}

    private enum Setting {
        // First, so a button that an owner already moved to its slot wins.
        SPECTATOR_MESSAGES(
                "SPECTATOR-MESSAGES", 22, "spectatormessages", "SPECTATOR-MESSAGES", Profile::isSpectatorMessages),
        DUEL_REQUEST("DUEL-REQUEST", 10, "duelrequest", "DUEL-REQUEST", Profile::isDuelRequest),
        SIDEBAR("SIDEBAR", 11, "scoreboard", "SIDEBAR", Profile::isSidebar),
        PARTY_INVITE("PARTY-INVITE", 12, "partyinvite", "SIDEBAR.PARTY-INVITE", Profile::isPartyInvites),
        PRIVATE_MESSAGE("PRIVATE-MESSAGE", 13, "privatemessage", "SIDEBAR.PRIVATE-MESSAGE", Profile::isPrivateMessages),
        HIDE_PLAYERS("HIDE-PLAYERS", 14, "playerhide", "SIDEBAR.HIDE-PLAYERS", profile -> !profile.isHidePlayers()),
        ALLOW_SPECTATORS("ALLOW-SPECTATORS", 15, "allowspectate", "SIDEBAR.ALLOW-SPECTATORS", Profile::isAllowSpectate),
        WORLD_TIME("WORLD-TIME", 16, "worldtime", "SIDEBAR.WORLD-TIME", null),
        AUTO_QUEUE("AUTO-QUEUE", 20, "autoqueue", "AUTO-QUEUE", Profile::isAutoQueue),
        PREFIX_VISIBILITY("PREFIX-VISIBILITY", 21, "prefixvisibility", "SIDEBAR.PREFIX-VISIBILITY", null),
        FLYING("FLYING", 23, "fly", "SIDEBAR.FLYING", Profile::isFlying);

        private final String key;
        private final int defaultSlot;
        private final String permission;
        private final String iconPath;

        /** Picks the ENABLED or DISABLED icon; null when the setting has one icon that shows its value. */
        private final Predicate<Profile> enabledIcon;

        Setting(String key, int defaultSlot, String permission, String iconPath, Predicate<Profile> enabledIcon) {
            this.key = key;
            this.defaultSlot = defaultSlot;
            this.permission = "zpp.settings." + permission;
            this.iconPath = "GUIS.PLAYER-SETTINGS.ICONS." + iconPath;
            this.enabledIcon = enabledIcon;
        }
    }

    public ProfileSettingsGui(final Profile profile) {
        super(GUIType.Profile_Settings);
        int rows = Math.clamp(GUIFile.getConfig().getInt("GUIS.PLAYER-SETTINGS.ROWS", 4), 1, 6);
        this.gui.put(
                1,
                InventoryUtil.createInventory(
                        GUIFile.getString("GUIS.PLAYER-SETTINGS.TITLE")
                                .replace("%player%", profile.getPlayer().getName()),
                        rows));
        this.profile = profile;
        loadSettingSlots(rows * 9);
        loadCustomItems(rows * 9);

        this.build();
    }

    private void loadSettingSlots(int size) {
        for (Setting setting : Setting.values()) {
            int slot = GUIFile.getConfig().getInt("GUIS.PLAYER-SETTINGS.SLOTS." + setting.key, setting.defaultSlot);
            if (slot < 0) continue;
            if (slot >= size) {
                Common.sendConsoleMMMessage("<red>Player settings slot out of range: " + setting.key);
                continue;
            }

            settingSlots.put(slot, setting);
        }
    }

    private ItemStack getSettingItem(Setting setting) {
        return switch (setting) {
            case WORLD_TIME ->
                GUIFile.getGuiItem(setting.iconPath)
                        .replace("%worldTime%", profile.getWorldTime().getName())
                        .get();
            case PREFIX_VISIBILITY ->
                GUIFile.getGuiItem(setting.iconPath)
                        .replace(
                                "%prefixVisibility%",
                                Objects.requireNonNullElse(
                                                profile.getPrefixVisibility(),
                                                ProfilePrefixVisibility.PREFIX_AND_SUFFIX)
                                        .getName())
                        .get();
            default ->
                GUIFile.getGuiItem(setting.iconPath + (setting.enabledIcon.test(profile) ? ".ENABLED" : ".DISABLED"))
                        .get();
        };
    }

    private void loadCustomItems(int size) {
        ConfigurationSection section = GUIFile.getConfig().getConfigurationSection("GUIS.PLAYER-SETTINGS.CUSTOM-ITEMS");
        if (section == null) return;

        for (String key : section.getKeys(false)) {
            if (!section.getBoolean(key + ".ENABLED", true)) continue;

            int slot = section.getInt(key + ".SLOT", -1);
            boolean stateful = section.isConfigurationSection(key + ".STATES");
            String placeholder = stateful ? section.getString(key + ".PLACEHOLDER", "") : null;
            CustomItemState enabled;
            CustomItemState disabled;
            try {
                enabled = loadCustomItemState(section, stateful ? key + ".STATES.ENABLED" : key);
                disabled = stateful ? loadCustomItemState(section, key + ".STATES.DISABLED") : null;
            } catch (IllegalArgumentException e) {
                Common.sendConsoleMMMessage("<red>Invalid material in player settings custom item: " + key);
                continue;
            }
            if (slot < 0
                    || slot >= size
                    || enabled == null
                    || (stateful && (disabled == null || placeholder.isBlank()))) {
                Common.sendConsoleMMMessage("<red>Invalid player settings custom item: " + key);
                continue;
            }

            customItems.put(
                    slot,
                    new CustomItem(enabled, disabled, placeholder, section.getString(key + ".ENABLED-VALUE", "true")));
        }
    }

    private static @Nullable CustomItemState loadCustomItemState(ConfigurationSection section, String path) {
        String command = section.getString(path + ".COMMAND", "");
        ItemStack item =
                GUIFile.getGuiItem(section.getCurrentPath() + "." + path).get();
        if (command.isBlank() || item == null) return null;

        return new CustomItemState(
                item,
                section.getString(path + ".PERMISSION", ""),
                "CONSOLE".equalsIgnoreCase(section.getString(path + ".EXECUTOR", "PLAYER")),
                command.startsWith("/") ? command.substring(1) : command,
                section.getBoolean(path + ".CLOSE-ON-CLICK", true));
    }

    /** Asks the placeholder every time, because the setting belongs to another plugin. */
    private CustomItemState currentState(CustomItem customItem) {
        if (customItem.placeholder() == null) return customItem.enabled();

        String value = resolvePlaceholder(customItem.placeholder()).trim();
        return value.equalsIgnoreCase(customItem.enabledValue()) ? customItem.enabled() : customItem.disabled();
    }

    protected String resolvePlaceholder(String placeholder) {
        Player owner = profile.getOnlinePlayer();
        if (owner == null || !SoftDependUtil.isPAPI_ENABLED) return placeholder;
        return PlaceholderAPI.setPlaceholders(owner, placeholder);
    }

    @Override
    public void open(Player player, int page) {
        update();
        super.open(player, page);
    }

    @Override
    public void build() {
        if (!Bukkit.isPrimaryThread()) {
            Bukkit.getScheduler().runTask(ZonePractice.getInstance(), () -> build());
            return;
        }
        Inventory inventory = gui.get(1);
        ItemStack fillerItem =
                GUIFile.getGuiItem("GUIS.PLAYER-SETTINGS.ICONS.FILLER-ITEM").get();

        for (int i = 0; i < inventory.getSize(); i++) inventory.setItem(i, fillerItem);

        update();
    }

    @Override
    public void update() {
        Inventory inventory = gui.get(1);

        settingSlots.forEach((slot, setting) -> inventory.setItem(slot, getSettingItem(setting)));

        customItems.forEach((slot, customItem) ->
                inventory.setItem(slot, currentState(customItem).item()));

        updatePlayers();
    }

    @Override
    public void handleClickEvent(InventoryClickEvent e) {
        Player player = (Player) e.getWhoClicked();
        Profile profile = ProfileManager.getInstance().getProfile(player);
        ItemStack item = e.getCurrentItem();
        int slot = e.getRawSlot();

        e.setCancelled(true);

        if (profile == null) return;
        if (item == null) return;
        if (item.equals(GUIManager.getFILLER_ITEM())) return;

        if (e.getView().getTopInventory().getSize() > slot) {
            if (profile != this.profile) {
                Common.sendLang(
                        player,
                        "PROFILE.CANT-CHANGE-TARGET-SETTINGS",
                        "%target%",
                        this.getProfile().getPlayer().getName());
                return;
            }

            CustomItem customItem = customItems.get(slot);
            if (customItem != null) {
                runCustomItem(player, currentState(customItem));
                if (customItem.placeholder() != null)
                    Bukkit.getScheduler().runTaskLater(ZonePractice.getInstance(), () -> update(), REFRESH_DELAY);
                return;
            }

            if (PlayerCooldown.isActive(player, CooldownObject.PLAYER_SETTINGS)) {
                Common.sendMMMessage(
                        player,
                        StringUtil.replaceSecondString(
                                LanguageManager.getString("PROFILE.TOGGLE-COOLDOWN"),
                                PlayerCooldown.getLeftInDouble(player, CooldownObject.PLAYER_SETTINGS)));
                return;
            }

            Setting setting = settingSlots.get(slot);
            if (setting == null) return;

            if (!player.hasPermission(setting.permission)) {
                Common.sendLang(
                        player,
                        setting == Setting.PRIVATE_MESSAGE ? "PROFILE.PRIVATE-MSG-OFF" : "PROFILE.NO-PERMISSION");
                return;
            }
            if (setting == Setting.SIDEBAR && !SidebarManager.getInstance().isSidebarGloballyEnabled()) {
                Common.sendLang(player, "PROFILE.SIDEBAR-GLOBALLY-DISABLED");
                return;
            }

            change(player, setting);

            update();
            if (!player.hasPermission("zpp.bypass.cooldown"))
                PlayerCooldown.addCooldown(
                        player, CooldownObject.PLAYER_SETTINGS, ConfigManager.getInt("PLAYER.SETTINGS-DELAY"));
        }
    }

    private void change(Player player, Setting setting) {
        switch (setting) {
            case DUEL_REQUEST -> profile.setDuelRequest(!profile.isDuelRequest());
            case AUTO_QUEUE -> profile.setAutoQueue(!profile.isAutoQueue());
            case PARTY_INVITE -> profile.setPartyInvites(!profile.isPartyInvites());
            case PRIVATE_MESSAGE -> profile.setPrivateMessages(!profile.isPrivateMessages());
            case ALLOW_SPECTATORS -> profile.setAllowSpectate(!profile.isAllowSpectate());
            case SPECTATOR_MESSAGES -> profile.setSpectatorMessages(!profile.isSpectatorMessages());
            case SIDEBAR -> {
                profile.setSidebar(!profile.isSidebar());

                if (profile.isSidebar()) SidebarManager.getInstance().loadSidebar(player);
                else SidebarManager.getInstance().unLoadSidebar(player);

                profile.getFile().saveSidebarSetting();
            }
            case HIDE_PLAYERS -> {
                profile.setHidePlayers(!profile.isHidePlayers());
                PlayerHider.getInstance().toggleLobbyVisibility(player);
            }
            case WORLD_TIME -> {
                profile.setWorldTime(ProfileWorldTime.getNextWorldTime(profile.getWorldTime()));
                PlayerUtil.setPlayerWorldTime(player);
            }
            case PREFIX_VISIBILITY -> {
                profile.setPrefixVisibility(ProfilePrefixVisibility.getNext(profile.getPrefixVisibility()));
                dev.nandi0813.practice.manager.inventory.InventoryUtil.setLobbyNametag(player, profile);
            }
            case FLYING -> {
                profile.setFlying(!profile.isFlying());

                if (profile.isFlying()) {
                    player.setAllowFlight(true);
                    player.setFlying(true);
                } else {
                    player.setFlying(false);
                    player.setAllowFlight(false);
                }
            }
        }
    }

    private static void runCustomItem(Player player, CustomItemState customItem) {
        if (!customItem.permission().isBlank() && !player.hasPermission(customItem.permission())) {
            Common.sendLang(player, "PROFILE.NO-PERMISSION");
            return;
        }

        String command = customItem.command().replace("%player%", player.getName());
        Bukkit.getScheduler().runTask(ZonePractice.getInstance(), () -> {
            if (customItem.closeOnClick()) player.closeInventory();

            if (customItem.console()) Bukkit.dispatchCommand(Bukkit.getConsoleSender(), command);
            else player.performCommand(command);
        });
    }
}
