package dev.nandi0813.practice.manager.gui.setup.arena;

import dev.nandi0813.practice.ZonePractice;
import dev.nandi0813.practice.manager.arena.ArenaManager;
import dev.nandi0813.practice.manager.arena.arenas.Arena;
import dev.nandi0813.practice.manager.arena.arenas.interfaces.DisplayArena;
import dev.nandi0813.practice.manager.backend.GUIFile;
import dev.nandi0813.practice.manager.gui.GUIItem;
import dev.nandi0813.practice.manager.gui.GUIManager;
import dev.nandi0813.practice.manager.gui.GUIType;
import dev.nandi0813.practice.manager.gui.PagedGui;
import dev.nandi0813.practice.util.Common;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import lombok.Getter;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

@Getter
public class ArenaSummaryGui extends PagedGui<DisplayArena> {

    private static final String PATH = "GUIS.SETUP.ARENA.ARENA-MANAGER";
    private static final int MAX_PAGES = 9;

    private static final String STATUS_ENABLED =
            GUIFile.getString("GUIS.SETUP.ARENA.ARENA-MANAGER.ICONS.ARENA-ICON.STATUS-NAMES.ENABLED");
    private static final String STATUS_DISABLED =
            GUIFile.getString("GUIS.SETUP.ARENA.ARENA-MANAGER.ICONS.ARENA-ICON.STATUS-NAMES.DISABLED");

    private final Map<Player, Integer> backToPage = new HashMap<>();

    public ArenaSummaryGui() {
        super(GUIType.Arena_Summary, 6, 36);

        this.build();
    }

    @Override
    protected List<DisplayArena> getEntries() {
        List<DisplayArena> arenas = new ArrayList<>(ArenaManager.getInstance().getNormalArenas());
        arenas.addAll(ArenaManager.getInstance().getFFAArenas());
        arenas.sort(Comparator.comparing(DisplayArena::getName, String.CASE_INSENSITIVE_ORDER));
        return arenas;
    }

    @Override
    protected String getTitle(int page) {
        return GUIFile.getString(PATH + ".TITLE").replace("%page%", String.valueOf(page));
    }

    @Override
    protected String getConfigPath() {
        return PATH;
    }

    @Override
    protected void decorate(Inventory inventory) {
        for (int i = 0; i < 9; i++) inventory.setItem(i, getFillerItem());
    }

    @Override
    public void build() {
        // Building is safe async; the shared maps are swapped on the main thread, so clicks never see half of them.
        Pages<DisplayArena> pages = buildPages(MAX_PAGES);
        Bukkit.getScheduler().runTask(ZonePractice.getInstance(), () -> {
            for (int page = pages.gui().size() + 1; page <= MAX_PAGES; page++)
                if (gui.containsKey(page)) removePage(page);

            gui.putAll(pages.gui());
            setSlots(pages);
        });
    }

    @Override
    public void update() {
        Bukkit.getScheduler().runTaskAsynchronously(ZonePractice.getInstance(), () -> {
            build();
            // Runs after the swap that build() scheduled.
            Bukkit.getScheduler().runTask(ZonePractice.getInstance(), this::updatePlayers);
        });
    }

    @Override
    protected void onFirstPageBack(Player player) {
        GUIManager.getInstance().searchGUI(GUIType.Setup_Hub).open(player);
    }

    @Override
    protected void onItemClick(Player player, DisplayArena arena, int page, InventoryClickEvent e) {
        if (e.getClick().isLeftClick()) {
            if (ArenaGUISetupManager.getInstance().getArenaSetupGUIs().containsKey(arena)) {
                ArenaGUISetupManager.open(arena, GUIType.Arena_Main, player);
                backToPage.put(player, page);
            }
        } else if (e.getClick().isRightClick()) arena.teleport(player);
    }

    @Override
    protected ItemStack getItem(DisplayArena arena) {
        String kind = arena instanceof Arena ? (arena.isBuild() ? "BUILD" : "NON-BUILD") : "FFA";
        GUIItem guiItem = GUIFile.getGuiItem(PATH + ".ICONS.ARENA-ICON." + kind);

        if (arena.getIcon() != null) {
            guiItem.setMaterial(arena.getIcon().getType());
            guiItem.setDamage(Common.getItemDamage(arena.getIcon()));
        }

        guiItem.replace("%arenaName%", arena.getName())
                .replace("%type%", arena.getType().getName())
                .replace("%state%", arena.isEnabled() ? STATUS_ENABLED : STATUS_DISABLED);

        if (arena instanceof Arena normalArena) {
            guiItem.replace(
                            "%assigned_ladders%",
                            String.valueOf(arena.getAssignedLadders().size()))
                    .replace(
                            "%assignable_ladders%",
                            String.valueOf(arena.getAssignableLadders().size()));
            if (arena.isBuild())
                guiItem.replace(
                        "%copies%", String.valueOf(normalArena.getCopies().size()));
        } else guiItem.replace("%build%", arena.isBuild() ? STATUS_ENABLED : STATUS_DISABLED);

        return guiItem.get();
    }
}
