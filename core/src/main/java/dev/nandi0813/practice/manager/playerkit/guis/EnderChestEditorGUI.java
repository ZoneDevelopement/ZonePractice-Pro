package dev.nandi0813.practice.manager.playerkit.guis;

import dev.nandi0813.practice.manager.gui.GUI;
import dev.nandi0813.practice.manager.gui.GUIManager;
import dev.nandi0813.practice.manager.gui.GUIType;
import dev.nandi0813.practice.manager.ladder.abstraction.playercustom.CustomLadder;

/** Edits the ender chest of a custom kit: the items the player gets in ender chests during its matches. */
public class EnderChestEditorGUI extends ContainerEditorGUI {

    private final CustomLadder customLadder;

    public EnderChestEditorGUI(GUI returnGui, CustomLadder customLadder) {
        super(
                GUIType.PlayerCustom_EnderChestEditor,
                returnGui,
                "<dark_gray>Ender Chest Contents",
                GUIManager.getFILLER_ITEM(),
                customLadder.getKitData().getEnderChest());
        this.customLadder = customLadder;
    }

    @Override
    protected void saveContents() {
        customLadder.getKitData().setEnderChest(contents);
    }
}
