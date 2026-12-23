package dev.nandi0813.practice.manager.gui.setup.ladder;

import dev.nandi0813.practice.manager.backend.GUIFile;
import dev.nandi0813.practice.manager.gui.GUIItem;
import dev.nandi0813.practice.manager.gui.GUIManager;
import dev.nandi0813.practice.manager.gui.GUIType;
import dev.nandi0813.practice.manager.gui.PagedLadderGui;
import dev.nandi0813.practice.manager.ladder.LadderManager;
import dev.nandi0813.practice.manager.ladder.abstraction.normal.NormalLadder;
import dev.nandi0813.practice.manager.queue.QueueModes;
import java.util.*;
import lombok.Getter;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

@Getter
public class LadderSummaryGui extends PagedLadderGui {

    private final Map<Player, Integer> backToPage = new HashMap<>();

    public LadderSummaryGui() {
        super(GUIType.Ladder_Summary);
        build();
    }

    @Override
    protected Collection<NormalLadder> getListedLadders() {
        return LadderManager.getInstance().getLadders();
    }

    @Override
    protected String getTitle(int page) {
        return GUIFile.getString("GUIS.SETUP.LADDER.LADDER-MANAGER.TITLE").replace("%page%", String.valueOf(page));
    }

    @Override
    protected String getConfigPath() {
        return "GUIS.SETUP.LADDER.LADDER-MANAGER";
    }

    @Override
    protected ItemStack getFirstPageLeftItem() {
        return GUIFile.getGuiItem("GUIS.SETUP.LADDER.LADDER-MANAGER.ICONS.BACK-TO")
                .get();
    }

    @Override
    protected void onFirstPageBack(Player player) {
        GUIManager.getInstance().searchGUI(GUIType.Setup_Hub).open(player);
    }

    @Override
    protected void onLadderClick(Player player, NormalLadder ladder, int page) {
        backToPage.put(player, page);
        LadderSetupManager.open(ladder, GUIType.Ladder_Main, player);
    }

    @Override
    protected ItemStack getLadderItem(NormalLadder ladder) {
        String enabledStatus =
                GUIFile.getString("GUIS.SETUP.LADDER.LADDER-MANAGER.ICONS.LADDER-ICON.STATUS-NAMES.ENABLED");
        String disabledStatus =
                GUIFile.getString("GUIS.SETUP.LADDER.LADDER-MANAGER.ICONS.LADDER-ICON.STATUS-NAMES.DISABLED");

        GUIItem guiItem = GUIFile.getGuiItem("GUIS.SETUP.LADDER.LADDER-MANAGER.ICONS.LADDER-ICON");
        guiItem.setLore(QueueModes.filterLore(guiItem.getLore()));
        guiItem = guiItem.replace("%ladder%", ladder.getName())
                .replace("%type%", ladder.getType().getName())
                .replace("%ladderState%", ladder.isEnabled() ? enabledStatus : disabledStatus)
                .replace("%rankedState%", ladder.isRanked() ? enabledStatus : disabledStatus)
                .replace("%freezeState%", ladder.isFrozen() ? enabledStatus : disabledStatus);

        if (ladder.getIcon() != null) {
            guiItem.setBaseItem(ladder.getIcon());
        }

        return guiItem.get();
    }
}
