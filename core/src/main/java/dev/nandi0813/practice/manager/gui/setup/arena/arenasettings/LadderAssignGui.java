package dev.nandi0813.practice.manager.gui.setup.arena.arenasettings;

import dev.nandi0813.practice.manager.arena.arenas.interfaces.DisplayArena;
import dev.nandi0813.practice.manager.backend.GUIFile;
import dev.nandi0813.practice.manager.gui.GUI;
import dev.nandi0813.practice.manager.gui.GUIManager;
import dev.nandi0813.practice.manager.gui.GUIType;
import dev.nandi0813.practice.manager.gui.setup.arena.ArenaGUISetupManager;
import dev.nandi0813.practice.manager.ladder.LadderManager;
import dev.nandi0813.practice.manager.ladder.abstraction.normal.NormalLadder;
import dev.nandi0813.practice.util.Common;
import dev.nandi0813.practice.util.InventoryUtil;
import dev.nandi0813.practice.util.PageUtil;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

public abstract class LadderAssignGui extends GUI {

    private static final int SPACES = 45;

    private final Map<Integer, Map<Integer, String>> ladderSlots = new HashMap<>();
    protected final DisplayArena arena;
    private final String configPath;

    protected LadderAssignGui(DisplayArena arena, String configPath) {
        super(GUIType.Arena_Ladders_Single);

        this.arena = arena;
        this.configPath = configPath;
    }

    protected abstract Collection<NormalLadder> getListedLadders();

    protected abstract ItemStack getLadderItem(NormalLadder ladder);

    protected abstract boolean canAssign(NormalLadder ladder);

    protected abstract GUIType getBackTarget();

    @Override
    public void build() {
        update();
    }

    @Override
    public void update() {
        List<NormalLadder> ladders = new ArrayList<>(getListedLadders());
        ladders.sort(Comparator.comparing(NormalLadder::getName, String::compareToIgnoreCase));

        Map<Integer, Inventory> existingInventories = new HashMap<>(gui);
        Map<Integer, Inventory> newGui = new HashMap<>();
        Map<Integer, Map<Integer, String>> newLadderSlots = new HashMap<>();

        for (int page = 1; PageUtil.isPageValid(ladders.size(), page, SPACES) || page == 1; page++) {
            Inventory inventory = existingInventories.get(page);
            String title = GUIFile.getString(configPath + ".TITLE")
                    .replace("%arenaName%", arena.getName())
                    .replace("%page%", String.valueOf(page));
            if (inventory == null || inventory.getSize() != 6 * 9) {
                inventory = InventoryUtil.createInventory(title, 6);
            } else {
                inventory.clear();
            }
            newGui.put(page, inventory);

            for (int i = 45; i < 54; i++) inventory.setItem(i, GUIManager.getFILLER_ITEM());

            Map<Integer, String> pageSlots = new HashMap<>();
            int startIndex = (page - 1) * SPACES;
            int endIndex = Math.min(startIndex + SPACES, ladders.size());
            for (int i = startIndex; i < endIndex; i++) {
                NormalLadder ladder = ladders.get(i);
                ItemStack ladderItem = getLadderItem(ladder);

                int slot = inventory.firstEmpty();
                if (slot == -1 || slot >= 45) {
                    break;
                }

                inventory.setItem(slot, ladderItem);
                pageSlots.put(slot, ladder.getName());
            }
            newLadderSlots.put(page, pageSlots);

            ItemStack left = page == 1
                    ? GUIFile.getGuiItem(configPath + ".ICONS.BACK-TO").get()
                    : GUIFile.getGuiItem(configPath + ".ICONS.PAGE-LEFT")
                            .replace("%page%", String.valueOf(page - 1))
                            .get();
            inventory.setItem(45, left);

            ItemStack right = PageUtil.isPageValid(ladders.size(), page + 1, SPACES)
                    ? GUIFile.getGuiItem(configPath + ".ICONS.PAGE-RIGHT")
                            .replace("%page%", String.valueOf(page + 1))
                            .get()
                    : GUIManager.getFILLER_ITEM();
            inventory.setItem(53, right);
        }

        ladderSlots.clear();
        ladderSlots.putAll(newLadderSlots);

        replacePages(newGui);
    }

    @Override
    public void handleClickEvent(InventoryClickEvent e) {
        Player player = (Player) e.getWhoClicked();
        Inventory inventory = e.getView().getTopInventory();

        int slot = e.getRawSlot();
        ItemStack item = e.getCurrentItem();
        e.setCancelled(true);

        if (inventory.getSize() <= slot) return;
        if (item == null) return;

        int page = inGuiPlayers.getOrDefault(player, 1);

        if (slot == 45) {
            if (page == 1) {
                ArenaGUISetupManager.open(arena, getBackTarget(), player);
            } else if (gui.containsKey(page - 1)) {
                open(player, page - 1);
            }
        } else if (slot == 53) {
            if (gui.containsKey(page + 1)) {
                open(player, page + 1);
            }
        } else if (ladderSlots.containsKey(page) && ladderSlots.get(page).containsKey(slot)) {
            NormalLadder ladder =
                    LadderManager.getInstance().getLadder(ladderSlots.get(page).get(slot));
            if (ladder != null) {
                if (arena.getAssignedLadders().contains(ladder)) {
                    if (!arena.isEnabled()) {
                        arena.getAssignedLadders().remove(ladder);

                        update();
                        GUIManager.getInstance()
                                .searchGUI(GUIType.Arena_Summary)
                                .update();
                    } else Common.sendLang(player, "COMMAND.SETUP.ARENA.CANT-REMOVE-LADDER");
                } else {
                    if (canAssign(ladder)) {
                        arena.getAssignedLadders().add(ladder);

                        update();
                        GUIManager.getInstance()
                                .searchGUI(GUIType.Arena_Summary)
                                .update();
                    }
                }
            } else update();
        }
    }
}
