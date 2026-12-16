package dev.nandi0813.practice.manager.gui.setup.ladder;

import dev.nandi0813.practice.ZonePractice;
import dev.nandi0813.practice.manager.gui.GUI;
import dev.nandi0813.practice.manager.gui.GUIManager;
import dev.nandi0813.practice.manager.gui.GUIType;
import dev.nandi0813.practice.manager.gui.setup.ladder.laddersettings.*;
import dev.nandi0813.practice.manager.gui.setup.ladder.laddersettings.Settings.SettingCategory;
import dev.nandi0813.practice.manager.gui.setup.ladder.laddersettings.Settings.SettingType;
import dev.nandi0813.practice.manager.gui.setup.ladder.laddersettings.Settings.SettingsGui;
import dev.nandi0813.practice.manager.ladder.LadderManager;
import dev.nandi0813.practice.manager.ladder.abstraction.Ladder;
import dev.nandi0813.practice.manager.ladder.abstraction.normal.NormalLadder;
import dev.nandi0813.practice.manager.ladder.type.Pillars;
import dev.nandi0813.practice.manager.ladder.type.Randomizer;
import dev.nandi0813.practice.manager.ladder.type.SkyWars;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;
import lombok.Getter;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.Listener;

@Getter
public class LadderSetupManager implements Listener {

    private static LadderSetupManager instance;

    public static LadderSetupManager getInstance() {
        if (instance == null) instance = new LadderSetupManager();
        return instance;
    }

    public static GUI getGUI(Ladder ladder, GUIType type) {
        Map<GUIType, GUI> guis = getInstance().ladderSetupGUIs.get(ladder);
        return guis == null ? null : guis.get(type);
    }

    public static void open(Ladder ladder, GUIType type, Player player) {
        GUI gui = getGUI(ladder, type);
        if (gui != null) gui.open(player);
    }

    public static void update(Ladder ladder, GUIType type) {
        GUI gui = getGUI(ladder, type);
        if (gui != null) gui.update();
    }

    private final Map<Ladder, Map<GUIType, GUI>> ladderSetupGUIs = new HashMap<>();

    public LadderSetupManager() {
        Bukkit.getPluginManager().registerEvents(this, ZonePractice.getInstance());
    }

    public void buildLadderSetupGUIs(NormalLadder ladder) {
        Map<GUIType, GUI> guis = new EnumMap<>(GUIType.class);

        guis.put(GUIType.Ladder_Main, new LadderMainGui(ladder));
        guis.put(GUIType.Ladder_Inventory, new InventoryGui(ladder));
        guis.put(GUIType.Ladder_EnderChest, new EnderChestSetupGui(ladder));
        guis.put(GUIType.Ladder_Effects, new LadderEffectsGui(ladder));
        guis.put(GUIType.Ladder_CustomKitExtra_unRanked, new CustomKitGui(ladder, false));
        guis.put(GUIType.Ladder_CustomKitExtra_Ranked, new CustomKitGui(ladder, true));
        guis.put(GUIType.Ladder_Settings, new SettingsGui(ladder));
        for (SettingCategory category : SettingCategory.values())
            if (category.isShown(ladder.getType())) guis.put(category.getGuiType(), new SettingsGui(ladder, category));
        guis.put(GUIType.Ladder_MatchType, new MatchTypeGui(ladder));

        if (ladder.getType().getSettingTypes().contains(SettingType.SHRINKING_BORDER))
            guis.put(GUIType.Ladder_ShrinkingBorder, new ShrinkingBorderGui(ladder));

        if (ladder.isBuild()) guis.put(GUIType.Ladder_DestroyableBlock, new DestroyableBlocksGui(ladder));

        if (ladder instanceof SkyWars) guis.put(GUIType.Ladder_SkyWarsLoot, new SkyWarsLootGui((SkyWars) ladder));
        if (ladder instanceof Pillars) guis.put(GUIType.Ladder_PillarsItems, new PillarsItemsGui((Pillars) ladder));
        if (ladder instanceof Randomizer randomizer)
            guis.put(GUIType.Ladder_RandomizerPool, new RandomizerPoolGui(randomizer));

        ladderSetupGUIs.put(ladder, guis);
    }

    public void loadGUIs() {
        GUIManager.getInstance().addGUI(new LadderSummaryGui());

        for (NormalLadder ladder : LadderManager.getInstance().getLadders()) buildLadderSetupGUIs(ladder);
    }

    public void removeLadderGUIs(Ladder ladder) {
        for (GUI gui : ladderSetupGUIs.get(ladder).values()) {
            for (Player player : gui.getInGuiPlayers().keySet()) {
                GUIManager.getInstance().searchGUI(GUIType.Setup_Hub).open(player);
            }
        }

        ladderSetupGUIs.remove(ladder);
        GUIManager.getInstance().searchGUI(GUIType.Ladder_Summary).update();
    }
}
