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

    private record CustomItem(
            ItemStack item, String permission, boolean console, String command, boolean closeOnClick) {}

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
            if (!section.getBoolean(key + ".ENABLED", true)) continue;

            int slot = section.getInt(key + ".SLOT", -1);
            String command = section.getString(key + ".COMMAND", "");
            if (slot < 0 || slot >= size || command.isBlank()) {
                Common.sendConsoleMMMessage("<red>Invalid player settings custom item: " + key);
                continue;
            }

            ItemStack item;
            try {
                item = GUIFile.getGuiItem("GUIS.PLAYER-SETTINGS.CUSTOM-ITEMS." + key)
                        .get();
            } catch (IllegalArgumentException e) {
                Common.sendConsoleMMMessage("<red>Invalid material in player settings custom item: " + key);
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
        }
    }

    @Override
    public void build() {
        Bukkit.getScheduler().runTaskAsynchronously(ZonePractice.getInstance(), () -> {
            Inventory inventory = gui.get(1);
            ItemStack fillerItem =
                    GUIFile.getGuiItem("GUIS.PLAYER-SETTINGS.ICONS.FILLER-ITEM").get();

            for (int i = 0; i < inventory.getSize(); i++) inventory.setItem(i, fillerItem);

            update();
        });
    }

    @Override
    public void update() {
        Inventory inventory = gui.get(1);

        settingSlots.forEach((slot, setting) -> inventory.setItem(slot, getSettingItem(setting)));

        customItems.forEach((slot, customItem) -> inventory.setItem(slot, customItem.item()));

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
                Common.sendMMMessage(
                        player,
                        LanguageManager.getString("PROFILE.CANT-CHANGE-TARGET-SETTINGS")
                                .replace(
                                        "%target%",
                                        this.getProfile().getPlayer().getName()));
                return;
            }

            CustomItem customItem = customItems.get(slot);
            if (customItem != null) {
                runCustomItem(player, customItem);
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
                    } else Common.sendMMMessage(player, LanguageManager.getString("PROFILE.NO-PERMISSION"));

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
                    } else Common.sendMMMessage(player, LanguageManager.getString("PROFILE.NO-PERMISSION"));

                    break;
                case SIDEBAR:
                    if (player.hasPermission("zpp.settings.scoreboard")) {
                        if (!SidebarManager.getInstance().isSidebarGloballyEnabled()) {
                            Common.sendMMMessage(
                                    player, LanguageManager.getString("PROFILE.SIDEBAR-GLOBALLY-DISABLED"));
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
                    } else Common.sendMMMessage(player, LanguageManager.getString("PROFILE.NO-PERMISSION"));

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
                    } else Common.sendMMMessage(player, LanguageManager.getString("PROFILE.NO-PERMISSION"));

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
                        } else Common.sendMMMessage(player, LanguageManager.getString("PROFILE.NO-PERMISSION"));
                    } else Common.sendMMMessage(player, LanguageManager.getString("PROFILE.PRIVATE-MSG-OFF"));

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
                    } else Common.sendMMMessage(player, LanguageManager.getString("PROFILE.NO-PERMISSION"));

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
                    } else Common.sendMMMessage(player, LanguageManager.getString("PROFILE.NO-PERMISSION"));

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
                    } else Common.sendMMMessage(player, LanguageManager.getString("PROFILE.NO-PERMISSION"));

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
                    } else Common.sendMMMessage(player, LanguageManager.getString("PROFILE.NO-PERMISSION"));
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
                    } else Common.sendMMMessage(player, LanguageManager.getString("PROFILE.NO-PERMISSION"));
                    break;
            }
        }
    }

    private static void runCustomItem(Player player, CustomItem customItem) {
        if (!customItem.permission().isBlank() && !player.hasPermission(customItem.permission())) {
            Common.sendMMMessage(player, LanguageManager.getString("PROFILE.NO-PERMISSION"));
            return;
        }

        String command = customItem.command().replace("%player%", player.getName());
        Bukkit.getScheduler().runTask(ZonePractice.getInstance(), () -> {
            if (customItem.closeOnClick()) player.closeInventory();

            if (customItem.console()) Bukkit.dispatchCommand(Bukkit.getConsoleSender(), command);
            else player.performCommand(command);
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
