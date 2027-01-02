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
import dev.nandi0813.practice.util.StringUtil;
import dev.nandi0813.practice.util.cooldown.CooldownObject;
import dev.nandi0813.practice.util.cooldown.PlayerCooldown;
import dev.nandi0813.practice.util.entityhider.PlayerHider;
import dev.nandi0813.practice.util.playerutil.PlayerUtil;
import java.util.HashMap;
import java.util.Map;
import lombok.Getter;
import org.bukkit.Bukkit;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

@Getter
public class ProfileSettingsGui extends GUI {

    private final Profile profile;
    private final Map<Integer, CustomItem> customItems = new HashMap<>();
    private final Map<Integer, Setting> settingSlots = new HashMap<>();
    private final Map<Integer, Boolean> customItemEnabledStates = new HashMap<>();

    private record CustomItemState(
            ItemStack item, String permission, boolean console, String command, boolean closeOnClick) {}

    private record CustomItem(
            ItemStack item,
            String permission,
            boolean console,
            String command,
            boolean closeOnClick,
            CustomItemState enabledState,
            CustomItemState disabledState) {

        private CustomItem(ItemStack item, String permission, boolean console, String command, boolean closeOnClick) {
            this(item, permission, console, command, closeOnClick, null, null);
        }

        private boolean isStateful() {
            return enabledState != null && disabledState != null;
        }
    }

    private enum Setting {
        DUEL_REQUEST("DUEL-REQUEST", 10),
        SIDEBAR("SIDEBAR", 11),
        PARTY_INVITE("PARTY-INVITE", 12),
        PRIVATE_MESSAGE("PRIVATE-MESSAGE", 13),
        HIDE_PLAYERS("HIDE-PLAYERS", 14),
        ALLOW_SPECTATORS("ALLOW-SPECTATORS", 15),
        WORLD_TIME("WORLD-TIME", 16),
        AUTO_QUEUE("AUTO-QUEUE", 20),
        PREFIX_VISIBILITY("PREFIX-VISIBILITY", 21),
        FLYING("FLYING", 23);

        private final String key;
        private final int defaultSlot;

        Setting(String key, int defaultSlot) {
            this.key = key;
            this.defaultSlot = defaultSlot;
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
            case DUEL_REQUEST -> getDuelRequestItem(profile.isDuelRequest());
            case SIDEBAR -> getSidebarItem(profile.isSidebar());
            case PARTY_INVITE -> getPartyInviteItem(profile.isPartyInvites());
            case PRIVATE_MESSAGE -> getPrivateMessageItem(profile.isPrivateMessages());
            case HIDE_PLAYERS -> getHidePlayersItem(profile.isHidePlayers());
            case ALLOW_SPECTATORS -> getAllowSpectatorsItem(profile.isAllowSpectate());
            case WORLD_TIME ->
                GUIFile.getGuiItem("GUIS.PLAYER-SETTINGS.ICONS.SIDEBAR.WORLD-TIME")
                        .replace("%worldTime%", profile.getWorldTime().getName())
                        .get();
            case AUTO_QUEUE -> getAutoQueueItem(profile.isAutoQueue());
            case PREFIX_VISIBILITY -> getPrefixVisibilityItem(profile.getPrefixVisibility());
            case FLYING -> getFlyingItem(profile.isFlying());
        };
    }

    private void loadCustomItems(int size) {
        ConfigurationSection section = GUIFile.getConfig().getConfigurationSection("GUIS.PLAYER-SETTINGS.CUSTOM-ITEMS");
        if (section == null) return;

        for (String key : section.getKeys(false)) {
            String basePath = "GUIS.PLAYER-SETTINGS.CUSTOM-ITEMS." + key;
            ConfigurationSection enabledSection = section.getConfigurationSection(key + ".ENABLED");
            ConfigurationSection disabledSection = section.getConfigurationSection(key + ".DISABLED");

            // Stateful custom item: both states share one inventory slot.
            if (enabledSection != null || disabledSection != null) {
                if (!section.getBoolean(key + ".ACTIVE", true)) continue;

                int slot = section.getInt(key + ".SLOT", -1);
                if (slot < 0 || slot >= size || enabledSection == null || disabledSection == null) {
                    Common.sendConsoleMMMessage("<red>Invalid stateful player settings custom item: " + key);
                    continue;
                }

                try {
                    CustomItemState enabled = loadCustomItemState(basePath + ".ENABLED");
                    CustomItemState disabled = loadCustomItemState(basePath + ".DISABLED");

                    if (enabled == null || disabled == null) {
                        Common.sendConsoleMMMessage("<red>Invalid enabled/disabled state in custom item: " + key);
                        continue;
                    }

                    customItems.put(slot, new CustomItem(enabled.item(), "", false, "", false, enabled, disabled));

                    // The first display uses ENABLED. The selected state is retained by this
                    // ProfileSettingsGui instance when the player closes and reopens the GUI.
                    customItemEnabledStates.put(slot, true);
                } catch (IllegalArgumentException e) {
                    Common.sendConsoleMMMessage("<red>Invalid material in stateful player settings custom item: " + key
                            + " (" + e.getMessage() + ")");
                }

                continue;
            }

            // Legacy static custom item: keep the existing flat configuration supported.
            if (!section.getBoolean(key + ".ENABLED", true)) continue;

            int slot = section.getInt(key + ".SLOT", -1);
            String command = section.getString(key + ".COMMAND", "");
            if (slot < 0 || slot >= size || command.isBlank()) {
                Common.sendConsoleMMMessage("<red>Invalid player settings custom item: " + key);
                continue;
            }

            try {
                ItemStack item = GUIFile.getGuiItem(basePath).get();
                if (item == null) {
                    Common.sendConsoleMMMessage("<red>Invalid item in player settings custom item: " + key);
                    continue;
                }

                customItems.put(
                        slot,
                        new CustomItem(
                                item,
                                section.getString(key + ".PERMISSION", ""),
                                "CONSOLE".equalsIgnoreCase(section.getString(key + ".EXECUTOR", "PLAYER")),
                                command.startsWith("/") ? command.substring(1) : command,
                                section.getBoolean(key + ".CLOSE-ON-CLICK", true)));
            } catch (IllegalArgumentException e) {
                Common.sendConsoleMMMessage("<red>Invalid material in player settings custom item: " + key);
            }
        }
    }

    private CustomItemState loadCustomItemState(String path) {
        ConfigurationSection section = GUIFile.getConfig().getConfigurationSection(path);
        if (section == null) return null;

        String command = section.getString("COMMAND", "");
        if (command.isBlank()) return null;

        ItemStack item = GUIFile.getGuiItem(path).get();
        if (item == null) return null;

        return new CustomItemState(
                item,
                section.getString("PERMISSION", ""),
                "CONSOLE".equalsIgnoreCase(section.getString("EXECUTOR", "PLAYER")),
                command.startsWith("/") ? command.substring(1) : command,
                section.getBoolean("CLOSE-ON-CLICK", true));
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

        customItems.forEach((slot, customItem) -> {
            if (!customItem.isStateful()) {
                inventory.setItem(slot, customItem.item());
                return;
            }

            boolean enabled = customItemEnabledStates.getOrDefault(slot, true);
            CustomItemState state = enabled ? customItem.enabledState() : customItem.disabledState();
            inventory.setItem(slot, state.item());
        });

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
                runCustomItem(player, slot, customItem);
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

            switch (setting) {
                case DUEL_REQUEST:
                    if (player.hasPermission("zpp.settings.duelrequest")) {
                        profile.setDuelRequest(!profile.isDuelRequest());

                        update();
                        if (!player.hasPermission("zpp.bypass.cooldown"))
                            PlayerCooldown.addCooldown(
                                    player,
                                    CooldownObject.PLAYER_SETTINGS,
                                    ConfigManager.getInt("PLAYER.SETTINGS-DELAY"));
                    } else Common.sendLang(player, "PROFILE.NO-PERMISSION");

                    break;
                case AUTO_QUEUE:
                    if (player.hasPermission("zpp.settings.autoqueue")) {
                        profile.setAutoQueue(!profile.isAutoQueue());

                        update();
                        if (!player.hasPermission("zpp.bypass.cooldown"))
                            PlayerCooldown.addCooldown(
                                    player,
                                    CooldownObject.PLAYER_SETTINGS,
                                    ConfigManager.getInt("PLAYER.SETTINGS-DELAY"));
                    } else Common.sendLang(player, "PROFILE.NO-PERMISSION");

                    break;
                case SIDEBAR:
                    if (player.hasPermission("zpp.settings.scoreboard")) {
                        if (!SidebarManager.getInstance().isSidebarGloballyEnabled()) {
                            Common.sendLang(player, "PROFILE.SIDEBAR-GLOBALLY-DISABLED");
                            return;
                        }

                        profile.setSidebar(!profile.isSidebar());

                        if (profile.isSidebar()) SidebarManager.getInstance().loadSidebar(player);
                        else SidebarManager.getInstance().unLoadSidebar(player);

                        profile.getFile().saveSidebarSetting();
                        update();
                        if (!player.hasPermission("zpp.bypass.cooldown"))
                            PlayerCooldown.addCooldown(
                                    player,
                                    CooldownObject.PLAYER_SETTINGS,
                                    ConfigManager.getInt("PLAYER.SETTINGS-DELAY"));
                    } else Common.sendLang(player, "PROFILE.NO-PERMISSION");

                    break;
                case PARTY_INVITE:
                    if (player.hasPermission("zpp.settings.partyinvite")) {
                        profile.setPartyInvites(!profile.isPartyInvites());

                        update();
                        if (!player.hasPermission("zpp.bypass.cooldown"))
                            PlayerCooldown.addCooldown(
                                    player,
                                    CooldownObject.PLAYER_SETTINGS,
                                    ConfigManager.getInt("PLAYER.SETTINGS-DELAY"));
                    } else Common.sendLang(player, "PROFILE.NO-PERMISSION");

                    break;
                case PRIVATE_MESSAGE:
                    if (player.hasPermission("zpp.settings.privatemessage")) {
                        if (player.hasPermission("zpp.settings.privatemessage")) {
                            profile.setPrivateMessages(!profile.isPrivateMessages());

                            update();
                            if (!player.hasPermission("zpp.bypass.cooldown"))
                                PlayerCooldown.addCooldown(
                                        player,
                                        CooldownObject.PLAYER_SETTINGS,
                                        ConfigManager.getInt("PLAYER.SETTINGS-DELAY"));
                        } else Common.sendLang(player, "PROFILE.NO-PERMISSION");
                    } else Common.sendLang(player, "PROFILE.PRIVATE-MSG-OFF");

                    break;
                case HIDE_PLAYERS:
                    if (player.hasPermission("zpp.settings.playerhide")) {
                        profile.setHidePlayers(!profile.isHidePlayers());
                        PlayerHider.getInstance().toggleLobbyVisibility(player);

                        update();
                        if (!player.hasPermission("zpp.bypass.cooldown"))
                            PlayerCooldown.addCooldown(
                                    player,
                                    CooldownObject.PLAYER_SETTINGS,
                                    ConfigManager.getInt("PLAYER.SETTINGS-DELAY"));
                    } else Common.sendLang(player, "PROFILE.NO-PERMISSION");

                    break;
                case ALLOW_SPECTATORS:
                    if (player.hasPermission("zpp.settings.allowspectate")) {
                        profile.setAllowSpectate(!profile.isAllowSpectate());

                        update();
                        if (!player.hasPermission("zpp.bypass.cooldown"))
                            PlayerCooldown.addCooldown(
                                    player,
                                    CooldownObject.PLAYER_SETTINGS,
                                    ConfigManager.getInt("PLAYER.SETTINGS-DELAY"));
                    } else Common.sendLang(player, "PROFILE.NO-PERMISSION");

                    break;
                case WORLD_TIME:
                    if (player.hasPermission("zpp.settings.worldtime")) {
                        ProfileWorldTime newTime = ProfileWorldTime.getNextWorldTime(profile.getWorldTime());
                        profile.setWorldTime(newTime);
                        PlayerUtil.setPlayerWorldTime(player);

                        update();
                        if (!player.hasPermission("zpp.bypass.cooldown"))
                            PlayerCooldown.addCooldown(
                                    player,
                                    CooldownObject.PLAYER_SETTINGS,
                                    ConfigManager.getInt("PLAYER.SETTINGS-DELAY"));
                    } else Common.sendLang(player, "PROFILE.NO-PERMISSION");

                    break;
                case FLYING:
                    if (player.hasPermission("zpp.settings.fly")) {
                        profile.setFlying(!profile.isFlying());

                        if (profile.isFlying()) {
                            player.setAllowFlight(true);
                            player.setFlying(true);
                        } else {
                            player.setFlying(false);
                            player.setAllowFlight(false);
                        }

                        update();
                        if (!player.hasPermission("zpp.bypass.cooldown"))
                            PlayerCooldown.addCooldown(
                                    player,
                                    CooldownObject.PLAYER_SETTINGS,
                                    ConfigManager.getInt("PLAYER.SETTINGS-DELAY"));
                    } else Common.sendLang(player, "PROFILE.NO-PERMISSION");
                    break;
                case PREFIX_VISIBILITY:
                    if (player.hasPermission("zpp.settings.prefixvisibility")) {
                        ProfilePrefixVisibility newVisibility =
                                ProfilePrefixVisibility.getNext(profile.getPrefixVisibility());
                        profile.setPrefixVisibility(newVisibility);
                        dev.nandi0813.practice.manager.inventory.InventoryUtil.setLobbyNametag(player, profile);

                        update();
                        if (!player.hasPermission("zpp.bypass.cooldown"))
                            PlayerCooldown.addCooldown(
                                    player,
                                    CooldownObject.PLAYER_SETTINGS,
                                    ConfigManager.getInt("PLAYER.SETTINGS-DELAY"));
                    } else Common.sendLang(player, "PROFILE.NO-PERMISSION");
                    break;
            }
        }
    }

    private void runCustomItem(Player player, int slot, CustomItem customItem) {
        boolean stateful = customItem.isStateful();
        boolean currentlyEnabled = customItemEnabledStates.getOrDefault(slot, true);

        CustomItemState state;
        if (stateful) {
            state = currentlyEnabled ? customItem.enabledState() : customItem.disabledState();
        } else {
            state = new CustomItemState(
                    customItem.item(),
                    customItem.permission(),
                    customItem.console(),
                    customItem.command(),
                    customItem.closeOnClick());
        }

        if (!state.permission().isBlank() && !player.hasPermission(state.permission())) {
            Common.sendLang(player, "PROFILE.NO-PERMISSION");
            return;
        }

        String command = state.command().replace("%player%", player.getName());
        Bukkit.getScheduler().runTask(ZonePractice.getInstance(), () -> {
            if (!player.isOnline()) return;

            if (state.closeOnClick()) player.closeInventory();

            if (state.console()) Bukkit.dispatchCommand(Bukkit.getConsoleSender(), command);
            else player.performCommand(command);

            if (stateful) {
                // Switch the GUI appearance after executing the command for the current state.
                customItemEnabledStates.put(slot, !currentlyEnabled);
                if (!state.closeOnClick()) update();
            }
        });
    }

    private static ItemStack getDuelRequestItem(boolean duelRequest) {
        if (duelRequest)
            return GUIFile.getGuiItem("GUIS.PLAYER-SETTINGS.ICONS.DUEL-REQUEST.ENABLED")
                    .get();

        return GUIFile.getGuiItem("GUIS.PLAYER-SETTINGS.ICONS.DUEL-REQUEST.DISABLED")
                .get();
    }

    private static ItemStack getAutoQueueItem(boolean autoQueue) {
        if (autoQueue)
            return GUIFile.getGuiItem("GUIS.PLAYER-SETTINGS.ICONS.AUTO-QUEUE.ENABLED")
                    .get();

        return GUIFile.getGuiItem("GUIS.PLAYER-SETTINGS.ICONS.AUTO-QUEUE.DISABLED")
                .get();
    }

    private static ItemStack getSidebarItem(boolean sidebar) {
        if (sidebar)
            return GUIFile.getGuiItem("GUIS.PLAYER-SETTINGS.ICONS.SIDEBAR.ENABLED")
                    .get();

        return GUIFile.getGuiItem("GUIS.PLAYER-SETTINGS.ICONS.SIDEBAR.DISABLED").get();
    }

    private static ItemStack getPartyInviteItem(boolean partyInvites) {
        if (partyInvites)
            return GUIFile.getGuiItem("GUIS.PLAYER-SETTINGS.ICONS.SIDEBAR.PARTY-INVITE.ENABLED")
                    .get();

        return GUIFile.getGuiItem("GUIS.PLAYER-SETTINGS.ICONS.SIDEBAR.PARTY-INVITE.DISABLED")
                .get();
    }

    private static ItemStack getPrivateMessageItem(boolean privatMessage) {
        if (privatMessage)
            return GUIFile.getGuiItem("GUIS.PLAYER-SETTINGS.ICONS.SIDEBAR.PRIVATE-MESSAGE.ENABLED")
                    .get();

        return GUIFile.getGuiItem("GUIS.PLAYER-SETTINGS.ICONS.SIDEBAR.PRIVATE-MESSAGE.DISABLED")
                .get();
    }

    private static ItemStack getHidePlayersItem(boolean hidePlayers) {
        if (!hidePlayers)
            return GUIFile.getGuiItem("GUIS.PLAYER-SETTINGS.ICONS.SIDEBAR.HIDE-PLAYERS.ENABLED")
                    .get();

        return GUIFile.getGuiItem("GUIS.PLAYER-SETTINGS.ICONS.SIDEBAR.HIDE-PLAYERS.DISABLED")
                .get();
    }

    private static ItemStack getAllowSpectatorsItem(boolean allowSpectate) {
        if (allowSpectate)
            return GUIFile.getGuiItem("GUIS.PLAYER-SETTINGS.ICONS.SIDEBAR.ALLOW-SPECTATORS.ENABLED")
                    .get();

        return GUIFile.getGuiItem("GUIS.PLAYER-SETTINGS.ICONS.SIDEBAR.ALLOW-SPECTATORS.DISABLED")
                .get();
    }

    private static ItemStack getFlyingItem(boolean flying) {
        if (flying) {
            return GUIFile.getGuiItem("GUIS.PLAYER-SETTINGS.ICONS.SIDEBAR.FLYING.ENABLED")
                    .get();
        } else {
            return GUIFile.getGuiItem("GUIS.PLAYER-SETTINGS.ICONS.SIDEBAR.FLYING.DISABLED")
                    .get();
        }
    }

    private static ItemStack getPrefixVisibilityItem(ProfilePrefixVisibility visibility) {
        if (visibility == null) {
            visibility = ProfilePrefixVisibility.PREFIX_AND_SUFFIX;
        }

        return GUIFile.getGuiItem("GUIS.PLAYER-SETTINGS.ICONS.SIDEBAR.PREFIX-VISIBILITY")
                .replace("%prefixVisibility%", visibility.getName())
                .get();
    }
}
