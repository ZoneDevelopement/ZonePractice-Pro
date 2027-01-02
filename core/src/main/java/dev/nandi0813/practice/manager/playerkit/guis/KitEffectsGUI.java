package dev.nandi0813.practice.manager.playerkit.guis;

import dev.nandi0813.practice.manager.gui.EffectEditorGui;
import dev.nandi0813.practice.manager.gui.GUIType;
import dev.nandi0813.practice.manager.ladder.abstraction.playercustom.CustomLadder;
import dev.nandi0813.practice.manager.playerkit.PlayerKitEditing;
import dev.nandi0813.practice.manager.playerkit.PlayerKitManager;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryCloseEvent;

public class KitEffectsGUI extends EffectEditorGui {

    private final MainGUI mainGUI;

    public KitEffectsGUI(CustomLadder customLadder, MainGUI mainGUI) {
        super(GUIType.PlayerCustom_Effects, customLadder, customLadder.getDisplayName());
        this.mainGUI = mainGUI;
    }

    @Override
    protected boolean canEdit(Player player) {
        return true;
    }

    @Override
    protected void back(Player player) {
        mainGUI.open(player);
    }

    @Override
    protected void onChange() {
        if (mainGUI != null) mainGUI.update();
    }

    @Override
    public void handleCloseEvent(InventoryCloseEvent e) {
        Player player = (Player) e.getPlayer();
        PlayerKitEditing editing = PlayerKitManager.getInstance().getEditing().get(player);
        if (editing != null) editing.reopenMainEditorLater(player);
    }
}
