package dev.nandi0813.practice.manager.gui.setup.hologram;

import dev.nandi0813.practice.manager.gui.GUI;
import dev.nandi0813.practice.manager.gui.GUIManager;
import dev.nandi0813.practice.manager.gui.GUIType;
import dev.nandi0813.practice.manager.leaderboard.hologram.Hologram;
import dev.nandi0813.practice.manager.leaderboard.hologram.HologramManager;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import lombok.Getter;
import org.bukkit.entity.Player;

@Getter
public class HologramSetupManager {

    private static HologramSetupManager instance;

    public static HologramSetupManager getInstance() {
        if (instance == null) instance = new HologramSetupManager();
        return instance;
    }

    private final Map<Hologram, Map<GUIType, GUI>> hologramSetupGUIs = new HashMap<>();

    public void buildHologramSetupGUIs(Hologram hologram) {
        Map<GUIType, GUI> guis = new HashMap<>();

        guis.put(GUIType.Hologram_Main, GUIManager.getInstance().addGUI(new HologramMainGui(hologram)));
        guis.put(GUIType.Hologram_Ladder, GUIManager.getInstance().addGUI(new LadderGui(hologram)));

        hologramSetupGUIs.put(hologram, guis);
    }

    public void loadGUIs() {
        GUIManager.getInstance().addGUI(new HologramSummaryGui());

        for (Hologram hologram : HologramManager.getInstance().getHolograms()) buildHologramSetupGUIs(hologram);
    }

    public void removeHologramGUIs(Hologram hologram) {
        for (GUI gui : hologramSetupGUIs.get(hologram).values()) {
            for (Player player : new ArrayList<>(gui.getInGuiPlayers().keySet())) {
                GUIManager.getInstance().searchGUI(GUIType.Setup_Hub).open(player);
            }
        }

        hologramSetupGUIs.remove(hologram);
        GUIManager.getInstance().searchGUI(GUIType.Hologram_Summary).update();
    }
}
