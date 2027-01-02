package dev.nandi0813.practice.manager.playerkit;

import dev.nandi0813.practice.ZonePractice;
import dev.nandi0813.practice.manager.gui.GUI;
import dev.nandi0813.practice.manager.gui.GUIManager;
import dev.nandi0813.practice.manager.ladder.abstraction.playercustom.CustomLadder;
import dev.nandi0813.practice.manager.playerkit.guis.ContainerEditorGUI;
import dev.nandi0813.practice.manager.playerkit.guis.EnderChestEditorGUI;
import dev.nandi0813.practice.manager.playerkit.guis.ShulkerBoxEditorGUI;
import dev.nandi0813.practice.manager.playerkit.items.KitItem;
import lombok.Getter;
import lombok.Setter;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

@Getter
public class PlayerKitEditing {

    private final CustomLadder customLadder;

    @Setter
    private KitItem kitItem;

    /** Set from picking an item for a slot of the shulker box or ender chest until its editor is open again. */
    private ShulkerBoxEditorGUI shulkerEditor;

    private EnderChestEditorGUI enderChestEditor;

    public PlayerKitEditing(CustomLadder customLadder) {
        this.customLadder = customLadder;
    }

    public boolean isEditingShulker() {
        return shulkerEditor != null;
    }

    public boolean isEditingEnderChest() {
        return enderChestEditor != null;
    }

    public void setContainerEditor(ContainerEditorGUI editor) {
        if (editor instanceof ShulkerBoxEditorGUI shulker) shulkerEditor = shulker;
        else enderChestEditor = (EnderChestEditorGUI) editor;
    }

    public void clearContainerEditor(ContainerEditorGUI editor) {
        if (shulkerEditor == editor) shulkerEditor = null;
        if (enderChestEditor == editor) enderChestEditor = null;
    }

    public void finishItemSelection(Player player) {
        // Both are set when a shulker box was picked for an ender chest slot and then edited.
        GUI editor = isEditingShulker()
                ? shulkerEditor
                : isEditingEnderChest() ? enderChestEditor : customLadder.getMainGUI();
        editor.update();
        editor.open(player);
    }

    public void reopenMainEditorLater(Player player) {
        Bukkit.getScheduler()
                .runTaskLater(
                        ZonePractice.getInstance(),
                        () -> {
                            if (!player.isOnline()
                                    || PlayerKitManager.getInstance()
                                                    .getEditing()
                                                    .get(player)
                                            != this
                                    || GUIManager.getInstance().getOpenGUI().containsKey(player)) {
                                return;
                            }

                            customLadder.getMainGUI().open(player);
                        },
                        5L);
    }
}
