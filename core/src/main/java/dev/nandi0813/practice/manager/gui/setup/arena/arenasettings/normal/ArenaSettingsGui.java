package dev.nandi0813.practice.manager.gui.setup.arena.arenasettings.normal;

import dev.nandi0813.practice.manager.arena.arenas.Arena;
import dev.nandi0813.practice.manager.backend.GUIFile;
import dev.nandi0813.practice.manager.gui.GUI;
import dev.nandi0813.practice.manager.gui.GUIManager;
import dev.nandi0813.practice.manager.gui.GUIType;
import dev.nandi0813.practice.manager.gui.setup.arena.ArenaGUISetupManager;
import dev.nandi0813.practice.manager.gui.setup.arena.ArenaSetupUtil;
import dev.nandi0813.practice.util.InventoryUtil;
import lombok.Getter;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

@Getter
public class ArenaSettingsGui extends GUI {

    private static final ItemStack BACK_TO_ITEM =
            GUIFile.getGuiItem("GUIS.SETUP.ARENA.ARENA-MAIN.ICONS.GO-BACK").get();

    private final Arena arena;

    public ArenaSettingsGui(Arena arena) {
        super(GUIType.Arena_Settings);
        this.gui.put(
                1,
                InventoryUtil.createInventory(
                        GUIFile.getString("GUIS.SETUP.ARENA.ARENA-SETTINGS.TITLE")
                                .replace("%arenaName%", arena.getName()),
                        4));
        this.arena = arena;

        build();
    }

    @Override
    public void build() {
        Inventory inventory = gui.get(1);

        inventory.setItem(27, BACK_TO_ITEM);
        for (int i : new int[] {28, 29, 30, 31, 32, 33, 34, 35}) inventory.setItem(i, GUIManager.getFILLER_ITEM());

        update();
    }

    @Override
    public void update() {
        Inventory inventory = gui.get(1);

        inventory.setItem(10, ArenaSetupUtil.getStaticBorderItem(arena));
        inventory.setItem(12, ArenaSetupUtil.getGatesItem(arena));
        inventory.setItem(14, ArenaSetupUtil.getTimeItem(arena));
        inventory.setItem(16, ArenaSetupUtil.getWeatherItem(arena));
        inventory.setItem(22, ArenaSetupUtil.getLocatorBarItem(arena));

        updatePlayers();
    }

    @Override
    public void handleClickEvent(InventoryClickEvent e) {
        Player player = (Player) e.getWhoClicked();
        Inventory inventory = e.getView().getTopInventory();

        int slot = e.getRawSlot();
        ItemStack currentItem = e.getCurrentItem();
        ClickType clickType = e.getClick();
        e.setCancelled(true);

        if (inventory.getSize() <= slot || currentItem == null) return;

        switch (slot) {
            case 10:
                arena.setStaticBorder(!arena.isStaticBorder());
                update();
                break;
            case 12:
                arena.setGateAnimation(
                        clickType.isRightClick()
                                ? arena.getGateAnimation().previous()
                                : arena.getGateAnimation().next());
                update();
                break;
            case 14:
                arena.setArenaTime(
                        clickType.isRightClick()
                                ? arena.getArenaTime().previous()
                                : arena.getArenaTime().next());
                update();
                break;
            case 16:
                arena.setArenaWeather(
                        clickType.isRightClick()
                                ? arena.getArenaWeather().previous()
                                : arena.getArenaWeather().next());
                update();
                break;
            case 22:
                arena.setLocatorBar(!arena.isLocatorBar());
                update();
                break;
            case 27:
                ArenaGUISetupManager.getGUI(arena, GUIType.Arena_Main).open(player);
                break;
        }
    }
}
