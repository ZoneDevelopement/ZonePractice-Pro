package dev.nandi0813.practice.manager.playerkit.guis;

import dev.nandi0813.practice.ZonePractice;
import dev.nandi0813.practice.manager.gui.GUI;
import dev.nandi0813.practice.manager.gui.GUIManager;
import dev.nandi0813.practice.manager.gui.GUIType;
import dev.nandi0813.practice.manager.playerkit.items.KitItem;
import java.util.Collections;
import java.util.List;
import java.util.function.IntConsumer;
import net.wesjd.anvilgui.AnvilGUI;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryType;

/** Changes one item of a custom kit and returns to the GUI it was opened from. */
abstract class KitItemEditGUI extends GUI {

    protected final KitItem kitItem;
    protected final GUI backTo;

    protected KitItemEditGUI(GUIType type, KitItem kitItem, GUI backTo) {
        super(type);
        this.kitItem = kitItem;
        this.backTo = backTo;
    }

    protected void openNumberInput(Player player, String title, int max, IntConsumer setter) {
        new AnvilGUI.Builder()
                .plugin(ZonePractice.getInstance())
                .onClose(stateSnapshot ->
                        Bukkit.getScheduler().runTaskLater(ZonePractice.getInstance(), () -> backTo.open(player), 2L))
                .onClick((anvilSlot, stateSnapshot) -> {
                    if (anvilSlot != AnvilGUI.Slot.OUTPUT) {
                        return Collections.emptyList();
                    }

                    try {
                        String text = stateSnapshot.getText();
                        if (text.startsWith("#")) text = text.replaceFirst("#", "");

                        int number = Integer.parseInt(text);
                        if (number < 1) {
                            return List.of(AnvilGUI.ResponseAction.replaceInputText("Invalid number"));
                        } else {
                            setter.accept(Math.min(number, max));
                            backTo.update();
                        }

                        return List.of(AnvilGUI.ResponseAction.close());
                    } catch (Exception exception) {
                        return List.of(AnvilGUI.ResponseAction.replaceInputText("Invalid number"));
                    }
                })
                .text("#")
                .title(title.replace("%max%", String.valueOf(max)))
                .open(player);
    }

    @Override
    public void handleCloseEvent(InventoryCloseEvent e) {
        Player player = (Player) e.getPlayer();

        Bukkit.getScheduler()
                .runTaskLater(
                        ZonePractice.getInstance(),
                        () -> {
                            if (player.getOpenInventory() != null
                                    && player.getOpenInventory().getType().equals(InventoryType.ANVIL)) {
                                return;
                            } else if (GUIManager.getInstance().getOpenGUI().containsKey(player)) {
                                return;
                            }

                            backTo.open(player);
                        },
                        5L);
    }
}
