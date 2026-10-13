package dev.nandi0813.practice.manager.gui.setup.ladder.laddersettings;

import dev.nandi0813.practice.manager.backend.GUIFile;
import dev.nandi0813.practice.manager.fight.border.BorderSettings;
import dev.nandi0813.practice.manager.gui.GUI;
import dev.nandi0813.practice.manager.gui.GUIItem;
import dev.nandi0813.practice.manager.gui.GUIManager;
import dev.nandi0813.practice.manager.gui.GUIType;
import dev.nandi0813.practice.manager.gui.setup.ladder.LadderSetupManager;
import dev.nandi0813.practice.manager.ladder.abstraction.normal.NormalLadder;
import dev.nandi0813.practice.util.Common;
import dev.nandi0813.practice.util.InventoryUtil;
import lombok.Getter;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;

@Getter
public class ShrinkingBorderGui extends GUI {

    private static final int BACK_SLOT = 0;
    private static final int TOGGLE_SLOT = 2;
    private static final int START_DELAY_SLOT = 3;
    private static final int SHRINK_DURATION_SLOT = 4;
    private static final int FINAL_SIZE_SLOT = 5;
    private static final int DAMAGE_SLOT = 6;
    private static final int DAMAGE_INTERVAL_SLOT = 7;

    private final NormalLadder ladder;

    public ShrinkingBorderGui(NormalLadder ladder) {
        super(GUIType.Ladder_ShrinkingBorder);
        this.gui.put(
                1,
                InventoryUtil.createInventory(
                        GUIFile.getString("GUIS.SETUP.LADDER.SHRINKING-BORDER.TITLE")
                                .replace("%ladder%", ladder.getName()),
                        1));
        this.ladder = ladder;

        build();
    }

    @Override
    public void build() {
        update();
    }

    @Override
    public void update() {
        Inventory inventory = gui.get(1);
        BorderSettings border = ladder.getBorderSettings();
        String path = "GUIS.SETUP.LADDER.SHRINKING-BORDER.ICONS.";

        inventory.setItem(BACK_SLOT, GUIFile.getGuiItem(path + "GO-BACK").get());
        String toggleState = border.isEnabled() ? "ENABLED" : "DISABLED";
        inventory.setItem(
                TOGGLE_SLOT,
                replaceValues(GUIFile.getGuiItem(path + "TOGGLE." + toggleState), border)
                        .get());
        inventory.setItem(
                START_DELAY_SLOT,
                replaceValues(GUIFile.getGuiItem(path + "START-DELAY"), border).get());
        inventory.setItem(
                SHRINK_DURATION_SLOT,
                replaceValues(GUIFile.getGuiItem(path + "SHRINK-DURATION"), border)
                        .get());
        inventory.setItem(
                FINAL_SIZE_SLOT,
                replaceValues(GUIFile.getGuiItem(path + "FINAL-SIZE"), border).get());
        inventory.setItem(
                DAMAGE_SLOT,
                replaceValues(GUIFile.getGuiItem(path + "DAMAGE"), border).get());
        inventory.setItem(
                DAMAGE_INTERVAL_SLOT,
                replaceValues(GUIFile.getGuiItem(path + "DAMAGE-INTERVAL"), border)
                        .get());

        for (int i = 0; i < inventory.getSize(); i++)
            if (inventory.getItem(i) == null) inventory.setItem(i, GUIManager.getFILLER_ITEM());

        updatePlayers();
    }

    @Override
    public void handleClickEvent(InventoryClickEvent e) {
        Player player = (Player) e.getWhoClicked();
        Inventory inventory = e.getView().getTopInventory();
        int slot = e.getRawSlot();

        e.setCancelled(true);

        if (inventory.getSize() <= slot) return;
        if (e.getCurrentItem() == null) return;

        if (slot == BACK_SLOT) {
            LadderSetupManager.getInstance()
                    .getLadderSetupGUIs()
                    .get(ladder)
                    .get(GUIType.Ladder_Settings)
                    .open(player);
            return;
        }

        if (ladder.isEnabled()) {
            Common.sendLang(player, "COMMAND.SETUP.LADDER.CANT-EDIT-ENABLED");
            return;
        }

        BorderSettings border = ladder.getBorderSettings();
        int direction = e.getClick().isLeftClick() ? -1 : (e.getClick().isRightClick() ? 1 : 0);
        boolean shift = e.getClick().isShiftClick();

        switch (slot) {
            case TOGGLE_SLOT -> border.setEnabled(!border.isEnabled());
            case START_DELAY_SLOT -> border.setStartDelay(border.getStartDelay() + direction * (shift ? 60 : 10));
            case SHRINK_DURATION_SLOT ->
                border.setShrinkDuration(border.getShrinkDuration() + direction * (shift ? 60 : 10));
            case FINAL_SIZE_SLOT -> border.setFinalSize(border.getFinalSize() + direction * (shift ? 10 : 1));
            case DAMAGE_SLOT -> border.setDamage(border.getDamage() + direction * (shift ? 2.0 : 0.5));
            case DAMAGE_INTERVAL_SLOT -> border.setDamageInterval(border.getDamageInterval() + direction);
            default -> {
                return;
            }
        }

        update();
        LadderSetupManager.getInstance()
                .getLadderSetupGUIs()
                .get(ladder)
                .get(GUIType.Ladder_Settings)
                .build();
    }

    public static GUIItem replaceValues(GUIItem item, BorderSettings border) {
        return item.replace("%startDelay%", String.valueOf(border.getStartDelay()))
                .replace("%shrinkDuration%", String.valueOf(border.getShrinkDuration()))
                .replace("%finalSize%", String.valueOf(border.getFinalSize()))
                .replace("%damage%", String.valueOf(border.getDamage()))
                .replace("%damageInterval%", String.valueOf(border.getDamageInterval()));
    }
}
