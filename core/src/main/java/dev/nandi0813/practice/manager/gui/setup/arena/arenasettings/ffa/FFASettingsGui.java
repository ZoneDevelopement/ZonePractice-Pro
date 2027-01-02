package dev.nandi0813.practice.manager.gui.setup.arena.arenasettings.ffa;

import dev.nandi0813.practice.manager.arena.arenas.FFAArena;
import dev.nandi0813.practice.manager.backend.GUIFile;
import dev.nandi0813.practice.manager.gui.GUI;
import dev.nandi0813.practice.manager.gui.GUIType;
import dev.nandi0813.practice.manager.gui.setup.arena.ArenaSetupUtil;
import dev.nandi0813.practice.util.Common;
import dev.nandi0813.practice.util.InventoryUtil;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Predicate;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

public class FFASettingsGui extends GUI {

    private static final String PATH = "GUIS.SETUP.FFA-ARENA.SETTINGS";

    private record Toggle(
            int slot,
            ItemStack enabledItem,
            ItemStack disabledItem,
            Predicate<FFAArena> getter,
            BiConsumer<FFAArena, Boolean> setter) {}

    private static final ItemStack GO_BACK_ITEM = icon("GO-BACK");
    private static final ItemStack FILLER_ITEM = icon("FILLER");
    private static final List<Toggle> TOGGLES = List.of(
            toggle(10, "BUILD", FFAArena::isBuild, FFAArena::setBuild),
            toggle(11, "MAP-BLOWABLE", FFAArena::isMapBlowable, FFAArena::setMapBlowable),
            toggle(12, "RE-KIT-AFTER-KILL", FFAArena::isReKitAfterKill, FFAArena::setReKitAfterKill),
            toggle(13, "ALLOW-PICKUP-ITEMS", FFAArena::isAllowPickupItems, FFAArena::setAllowPickupItems),
            toggle(14, "LOBBY-AFTER-DEATH", FFAArena::isLobbyAfterDeath, FFAArena::setLobbyAfterDeath),
            toggle(15, "HEALTH-BELOW-NAME", FFAArena::isHealthBelowName, FFAArena::setHealthBelowName),
            toggle(16, "HEALTH-RESET-ON-KILL", FFAArena::isHealthResetOnKill, FFAArena::setHealthResetOnKill),
            toggle(17, "ALLOW-DROP-ITEMS", FFAArena::isAllowDropItems, FFAArena::setAllowDropItems),
            toggle(19, "PROTECT-ARENA-BLOCKS", FFAArena::isProtectArenaBlocks, FFAArena::setProtectArenaBlocks));

    private final FFAArena ffaArena;
    private final ArenaMainGui arenaMainGui;

    public FFASettingsGui(FFAArena ffaArena, ArenaMainGui arenaMainGui) {
        super(GUIType.FFA_Arena_Settings);

        this.gui.put(
                1,
                InventoryUtil.createInventory(
                        GUIFile.getString(PATH + ".TITLE").replace("%arenaName%", ffaArena.getName()), 4));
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

        for (Toggle toggle : TOGGLES)
            inventory.setItem(
                    toggle.slot(), toggle.getter().test(ffaArena) ? toggle.enabledItem() : toggle.disabledItem());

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
                case 20 -> ffaArena.setStaticBorder(!ffaArena.isStaticBorder());
                case 21 ->
                    ffaArena.setArenaTime(
                            e.getClick().isRightClick()
                                    ? ffaArena.getArenaTime().previous()
                                    : ffaArena.getArenaTime().next());
                case 23 ->
                    ffaArena.setArenaWeather(
                            e.getClick().isRightClick()
                                    ? ffaArena.getArenaWeather().previous()
                                    : ffaArena.getArenaWeather().next());
                case 25 -> ffaArena.setLocatorBar(!ffaArena.isLocatorBar());
                case 27 -> {
                    arenaMainGui.open(player);
                    return;
                }
                default -> {
                    Toggle toggle = TOGGLES.stream()
                            .filter(t -> t.slot() == e.getRawSlot())
                            .findFirst()
                            .orElse(null);
                    if (toggle == null) return;
                    toggle.setter().accept(ffaArena, !toggle.getter().test(ffaArena));
                }
            }
            this.update();
        } catch (IllegalStateException exception) {
            Common.sendMMMessage(player, "<red>" + exception.getMessage());
        }
    }

    private static ItemStack icon(String key) {
        return GUIFile.getGuiItem(PATH + ".ICONS." + key).get();
    }

    private static Toggle toggle(
            int slot, String key, Predicate<FFAArena> getter, BiConsumer<FFAArena, Boolean> setter) {
        return new Toggle(slot, icon(key + ".ENABLED"), icon(key + ".DISABLED"), getter, setter);
    }
}
