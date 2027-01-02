package dev.nandi0813.practice.manager.gui.setup.ladder.laddersettings;

import dev.nandi0813.practice.manager.gui.EffectEditorGui;
import dev.nandi0813.practice.manager.gui.GUIType;
import dev.nandi0813.practice.manager.gui.setup.ladder.LadderSetupManager;
import dev.nandi0813.practice.manager.ladder.abstraction.normal.NormalLadder;
import dev.nandi0813.practice.util.Common;
import org.bukkit.entity.Player;

public class LadderEffectsGui extends EffectEditorGui {

    public LadderEffectsGui(NormalLadder ladder) {
        super(GUIType.Ladder_Effects, ladder, ladder.getName());
    }

    @Override
    protected boolean canEdit(Player player) {
        if (!ladder.isEnabled()) return true;
        Common.sendLang(player, "COMMAND.SETUP.LADDER.CANT-EDIT-ENABLED");
        return false;
    }

    @Override
    protected void back(Player player) {
        LadderSetupManager.open(ladder, GUIType.Ladder_Inventory, player);
    }

    @Override
    protected void onChange() {
        LadderSetupManager.update(ladder, GUIType.Ladder_Inventory);
    }
}
