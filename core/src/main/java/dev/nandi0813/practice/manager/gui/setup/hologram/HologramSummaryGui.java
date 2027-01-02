package dev.nandi0813.practice.manager.gui.setup.hologram;

import dev.nandi0813.practice.manager.backend.GUIFile;
import dev.nandi0813.practice.manager.gui.GUIManager;
import dev.nandi0813.practice.manager.gui.GUIType;
import dev.nandi0813.practice.manager.gui.PagedGui;
import dev.nandi0813.practice.manager.leaderboard.hologram.Hologram;
import dev.nandi0813.practice.manager.leaderboard.hologram.HologramManager;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.ItemStack;

public class HologramSummaryGui extends PagedGui<Hologram> {

    private static final String PATH = "GUIS.SETUP.HOLOGRAM.HOLOGRAM-MANAGER";

    public HologramSummaryGui() {
        super(GUIType.Hologram_Summary, 3, 18);

        build();
    }

    @Override
    protected List<Hologram> getEntries() {
        List<Hologram> holograms = new ArrayList<>(HologramManager.getInstance().getHolograms());
        holograms.sort(Comparator.comparing(Hologram::getName, String::compareToIgnoreCase));
        return holograms;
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
    protected void onFirstPageBack(Player player) {
        GUIManager.getInstance().searchGUI(GUIType.Setup_Hub).open(player);
    }

    @Override
    protected void onItemClick(Player player, Hologram hologram, int page, InventoryClickEvent e) {
        if (e.getClick().isRightClick())
            player.teleport(hologram.getBaseLocation().clone().subtract(0, -2, 0));
        else
            HologramSetupManager.getInstance()
                    .getHologramSetupGUIs()
                    .get(hologram)
                    .get(GUIType.Hologram_Main)
                    .open(player);
    }

    @Override
    protected ItemStack getItem(Hologram hologram) {
        return GUIFile.getGuiItem("GUIS.SETUP.HOLOGRAM.HOLOGRAM-MANAGER.ICONS.HOLOGRAM-ICON")
                .replace("%hologramName%", hologram.getName())
                .replace(
                        "%state%",
                        (hologram.isEnabled()
                                ? GUIFile.getString(
                                        "GUIS.SETUP.HOLOGRAM.HOLOGRAM-MANAGER.ICONS.HOLOGRAM-ICON.STATUS-NAMES.ENABLED")
                                : GUIFile.getString(
                                        "GUIS.SETUP.HOLOGRAM.HOLOGRAM-MANAGER.ICONS.HOLOGRAM-ICON.STATUS-NAMES.DISABLED")))
                .replace(
                        "%type%",
                        (hologram.getHologramType() != null
                                ? hologram.getHologramType().getName()
                                : GUIFile.getString(
                                        "GUIS.SETUP.HOLOGRAM.HOLOGRAM-MANAGER.ICONS.HOLOGRAM-ICON.STATUS-NAMES.TYPE-NULL")))
                .replace("%statsShow%", String.valueOf(hologram.getShowStat()))
                .get();
    }
}
