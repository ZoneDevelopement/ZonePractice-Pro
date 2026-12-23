package dev.nandi0813.practice.manager.gui.setup.arena.arenasettings.ffa;

import dev.nandi0813.practice.manager.arena.arenas.FFAArena;
import dev.nandi0813.practice.manager.backend.GUIFile;
import dev.nandi0813.practice.manager.gui.GUI;
import dev.nandi0813.practice.manager.gui.GUIType;
import dev.nandi0813.practice.manager.gui.setup.arena.ArenaSetupUtil;
import dev.nandi0813.practice.util.Common;
import dev.nandi0813.practice.util.InventoryUtil;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

public class FFASettingsGui extends GUI {

    private static final ItemStack GO_BACK_ITEM =
            GUIFile.getGuiItem("GUIS.SETUP.FFA-ARENA.SETTINGS.ICONS.GO-BACK").get();
    private static final ItemStack FILLER_ITEM =
            GUIFile.getGuiItem("GUIS.SETUP.FFA-ARENA.SETTINGS.ICONS.FILLER").get();
    private static final ItemStack BUILD_ENABLED_ITEM = GUIFile.getGuiItem(
                    "GUIS.SETUP.FFA-ARENA.SETTINGS.ICONS.BUILD.ENABLED")
            .get();
    private static final ItemStack BUILD_DISABLED_ITEM = GUIFile.getGuiItem(
                    "GUIS.SETUP.FFA-ARENA.SETTINGS.ICONS.BUILD.DISABLED")
            .get();
    private static final ItemStack TNT_ENABLED_ITEM = GUIFile.getGuiItem(
                    "GUIS.SETUP.FFA-ARENA.SETTINGS.ICONS.MAP-BLOWABLE.ENABLED")
            .get();
    private static final ItemStack TNT_DISABLED_ITEM = GUIFile.getGuiItem(
                    "GUIS.SETUP.FFA-ARENA.SETTINGS.ICONS.MAP-BLOWABLE.DISABLED")
            .get();
    private static final ItemStack REKIT_ENABLED_ITEM = GUIFile.getGuiItem(
                    "GUIS.SETUP.FFA-ARENA.SETTINGS.ICONS.RE-KIT-AFTER-KILL.ENABLED")
            .get();
    private static final ItemStack REKIT_DISABLED_ITEM = GUIFile.getGuiItem(
                    "GUIS.SETUP.FFA-ARENA.SETTINGS.ICONS.RE-KIT-AFTER-KILL.DISABLED")
            .get();
    private static final ItemStack HEALTH_BELOW_NAME_ENABLED_ITEM = GUIFile.getGuiItem(
                    "GUIS.SETUP.FFA-ARENA.SETTINGS.ICONS.HEALTH-BELOW-NAME.ENABLED")
            .get();
    private static final ItemStack HEALTH_BELOW_NAME_DISABLED_ITEM = GUIFile.getGuiItem(
                    "GUIS.SETUP.FFA-ARENA.SETTINGS.ICONS.HEALTH-BELOW-NAME.DISABLED")
            .get();
    private static final ItemStack HEALTH_RESET_ENABLED_ITEM = GUIFile.getGuiItem(
                    "GUIS.SETUP.FFA-ARENA.SETTINGS.ICONS.HEALTH-RESET-ON-KILL.ENABLED")
            .get();
    private static final ItemStack HEALTH_RESET_DISABLED_ITEM = GUIFile.getGuiItem(
                    "GUIS.SETUP.FFA-ARENA.SETTINGS.ICONS.HEALTH-RESET-ON-KILL.DISABLED")
            .get();
    private static final ItemStack LOBBYDEATH_ENABLED_ITEM = GUIFile.getGuiItem(
                    "GUIS.SETUP.FFA-ARENA.SETTINGS.ICONS.LOBBY-AFTER-DEATH.ENABLED")
            .get();
    private static final ItemStack LOBBYDEATH_DISABLED_ITEM = GUIFile.getGuiItem(
                    "GUIS.SETUP.FFA-ARENA.SETTINGS.ICONS.LOBBY-AFTER-DEATH.DISABLED")
            .get();
    private static final ItemStack ALLOW_DROP_ENABLED_ITEM = GUIFile.getGuiItem(
                    "GUIS.SETUP.FFA-ARENA.SETTINGS.ICONS.ALLOW-DROP-ITEMS.ENABLED")
            .get();
    private static final ItemStack ALLOW_DROP_DISABLED_ITEM = GUIFile.getGuiItem(
                    "GUIS.SETUP.FFA-ARENA.SETTINGS.ICONS.ALLOW-DROP-ITEMS.DISABLED")
            .get();
    private static final ItemStack ALLOW_PICKUP_ENABLED_ITEM = GUIFile.getGuiItem(
                    "GUIS.SETUP.FFA-ARENA.SETTINGS.ICONS.ALLOW-PICKUP-ITEMS.ENABLED")
            .get();
    private static final ItemStack ALLOW_PICKUP_DISABLED_ITEM = GUIFile.getGuiItem(
                    "GUIS.SETUP.FFA-ARENA.SETTINGS.ICONS.ALLOW-PICKUP-ITEMS.DISABLED")
            .get();
    private static final ItemStack PROTECT_ENABLED_ITEM = GUIFile.getGuiItem(
                    "GUIS.SETUP.FFA-ARENA.SETTINGS.ICONS.PROTECT-ARENA-BLOCKS.ENABLED")
            .get();
    private static final ItemStack PROTECT_DISABLED_ITEM = GUIFile.getGuiItem(
                    "GUIS.SETUP.FFA-ARENA.SETTINGS.ICONS.PROTECT-ARENA-BLOCKS.DISABLED")
            .get();

    private final FFAArena ffaArena;
    private final ArenaMainGui arenaMainGui;

    public FFASettingsGui(FFAArena ffaArena, ArenaMainGui arenaMainGui) {
        super(GUIType.FFA_Arena_Settings);

        this.gui.put(
                1,
                InventoryUtil.createInventory(
                        GUIFile.getString("GUIS.SETUP.FFA-ARENA.SETTINGS.TITLE")
                                .replace("%arenaName%", ffaArena.getName()),
                        4));
        this.ffaArena = ffaArena;
        this.arenaMainGui = arenaMainGui;

        this.build();
    }

    @Override
    public void build() {
        Inventory inventory = this.gui.get(1);

        inventory.setItem(27, GO_BACK_ITEM);
        for (int i : new int[] {28, 29, 30, 31, 32, 33, 34, 35}) {
            inventory.setItem(i, FILLER_ITEM);
        }

        this.update();
    }

    @Override
    public void update() {
        Inventory inventory = this.gui.get(1);

        if (ffaArena.isBuild()) {
            inventory.setItem(10, BUILD_ENABLED_ITEM);
        } else {
            inventory.setItem(10, BUILD_DISABLED_ITEM);
        }

        if (ffaArena.isMapBlowable()) {
            inventory.setItem(11, TNT_ENABLED_ITEM);
        } else {
            inventory.setItem(11, TNT_DISABLED_ITEM);
        }

        if (ffaArena.isReKitAfterKill()) {
            inventory.setItem(12, REKIT_ENABLED_ITEM);
        } else {
            inventory.setItem(12, REKIT_DISABLED_ITEM);
        }

        if (ffaArena.isLobbyAfterDeath()) {
            inventory.setItem(14, LOBBYDEATH_ENABLED_ITEM);
        } else {
            inventory.setItem(14, LOBBYDEATH_DISABLED_ITEM);
        }

        if (ffaArena.isHealthBelowName()) {
            inventory.setItem(15, HEALTH_BELOW_NAME_ENABLED_ITEM);
        } else {
            inventory.setItem(15, HEALTH_BELOW_NAME_DISABLED_ITEM);
        }

        if (ffaArena.isHealthResetOnKill()) {
            inventory.setItem(16, HEALTH_RESET_ENABLED_ITEM);
        } else {
            inventory.setItem(16, HEALTH_RESET_DISABLED_ITEM);
        }

        if (ffaArena.isAllowDropItems()) {
            inventory.setItem(17, ALLOW_DROP_ENABLED_ITEM);
        } else {
            inventory.setItem(17, ALLOW_DROP_DISABLED_ITEM);
        }

        if (ffaArena.isAllowPickupItems()) {
            inventory.setItem(13, ALLOW_PICKUP_ENABLED_ITEM);
        } else {
            inventory.setItem(13, ALLOW_PICKUP_DISABLED_ITEM);
        }

        if (ffaArena.isProtectArenaBlocks()) {
            inventory.setItem(19, PROTECT_ENABLED_ITEM);
        } else {
            inventory.setItem(19, PROTECT_DISABLED_ITEM);
        }

        inventory.setItem(20, ArenaSetupUtil.getStaticBorderItem(ffaArena));
        inventory.setItem(21, ArenaSetupUtil.getTimeItem(ffaArena));
        inventory.setItem(23, ArenaSetupUtil.getWeatherItem(ffaArena));
        inventory.setItem(25, ArenaSetupUtil.getLocatorBarItem(ffaArena));

        this.updatePlayers();
    }

    @Override
    public void handleClickEvent(InventoryClickEvent e) {
        Player player = (Player) e.getWhoClicked();

        e.setCancelled(true);

        try {
            switch (e.getRawSlot()) {
                case 10:
                    ffaArena.setBuild(!ffaArena.isBuild());
                    this.update();
                    break;
                case 11:
                    ffaArena.setMapBlowable(!ffaArena.isMapBlowable());
                    this.update();
                    break;
                case 12:
                    ffaArena.setReKitAfterKill(!ffaArena.isReKitAfterKill());
                    this.update();
                    break;
                case 14:
                    ffaArena.setLobbyAfterDeath(!ffaArena.isLobbyAfterDeath());
                    this.update();
                    break;
                case 16:
                    ffaArena.setHealthResetOnKill(!ffaArena.isHealthResetOnKill());
                    this.update();
                    break;
                case 15:
                    ffaArena.setHealthBelowName(!ffaArena.isHealthBelowName());
                    this.update();
                    break;
                case 17:
                    ffaArena.setAllowDropItems(!ffaArena.isAllowDropItems());
                    this.update();
                    break;
                case 13:
                    ffaArena.setAllowPickupItems(!ffaArena.isAllowPickupItems());
                    this.update();
                    break;
                case 19:
                    ffaArena.setProtectArenaBlocks(!ffaArena.isProtectArenaBlocks());
                    this.update();
                    break;
                case 20:
                    ffaArena.setStaticBorder(!ffaArena.isStaticBorder());
                    this.update();
                    break;
                case 21:
                    ffaArena.setArenaTime(
                            e.getClick().isRightClick()
                                    ? ffaArena.getArenaTime().previous()
                                    : ffaArena.getArenaTime().next());
                    this.update();
                    break;
                case 23:
                    ffaArena.setArenaWeather(
                            e.getClick().isRightClick()
                                    ? ffaArena.getArenaWeather().previous()
                                    : ffaArena.getArenaWeather().next());
                    this.update();
                    break;
                case 25:
                    ffaArena.setLocatorBar(!ffaArena.isLocatorBar());
                    this.update();
                    break;
                case 27:
                    arenaMainGui.open(player);
                    break;
            }

        } catch (IllegalStateException exception) {
            Common.sendMMMessage(player, "<red>" + exception.getMessage());
        }
    }
}
