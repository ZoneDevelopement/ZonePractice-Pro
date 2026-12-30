package dev.nandi0813.practice.manager.gui.guis.selectors;

import dev.nandi0813.practice.manager.backend.GUIFile;
import dev.nandi0813.practice.manager.duel.DuelManager;
import dev.nandi0813.practice.manager.duel.DuelRequest;
import dev.nandi0813.practice.manager.fight.match.enums.MatchType;
import dev.nandi0813.practice.manager.fight.match.enums.WeightClass;
import dev.nandi0813.practice.manager.gui.GUIItem;
import dev.nandi0813.practice.manager.gui.GUIType;
import dev.nandi0813.practice.manager.gui.guis.queue.QueueSelectorGui;
import dev.nandi0813.practice.manager.ladder.abstraction.Ladder;
import dev.nandi0813.practice.manager.ladder.abstraction.normal.NormalLadder;
import dev.nandi0813.practice.manager.ladder.abstraction.playercustom.CustomLadder;
import dev.nandi0813.practice.manager.profile.Profile;
import dev.nandi0813.practice.util.Common;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryView;
import org.bukkit.inventory.ItemStack;

public class DuelLadderSelectorGui extends QueueSelectorGui {

    // Assigned after super() builds; the hooks below run from the QueueSelectorGui constructor.
    private Profile profile;

    public DuelLadderSelectorGui(Profile profile) {
        super(GUIType.Duel_Ladder_Selector);
        this.profile = profile;
        update(true);
    }

    @Override
    protected long getUpdateCooldownMinutes() {
        return 0;
    }

    @Override
    protected String getQueueConfigPath() {
        return "QUEUE.UNRANKED";
    }

    @Override
    protected String getGuiConfigPath() {
        return "GUIS.DUEL-GUI";
    }

    @Override
    protected WeightClass getWeightClass() {
        return WeightClass.UNRANKED;
    }

    @Override
    protected boolean isRanked() {
        return false;
    }

    @Override
    protected boolean isValidLadder(NormalLadder ladder) {
        return ladder.isUnranked();
    }

    @Override
    protected boolean isReservedSlot(int slot, int inventorySize) {
        return super.isReservedSlot(slot, inventorySize) || slot == inventorySize - 1;
    }

    @Override
    protected void decoratePage(int pageId, Inventory inventory) {
        int slot = inventory.getSize() - 1;
        CustomLadder custom = profile == null ? null : profile.getSelectedCustomLadder();
        if (custom == null) {
            ItemStack filler =
                    GUIFile.getGuiItem("GUIS.DUEL-GUI.ICONS.FILLER-ITEM").get();
            if (filler != null) inventory.setItem(slot, filler);
            return;
        }

        GUIItem template = GUIFile.getGuiItem("GUIS.SELECTORS.LADDER-SELECTOR.ICONS.BASE-CUSTOM-PLAYER-KIT-ICON");
        GUIItem item = template.cloneItem();
        if (custom.getIcon() != null) item.setBaseItem(custom.getIcon());
        if (item.getName() == null) item.setName(template.getName());
        inventory.setItem(slot, item.get());
    }

    @Override
    protected boolean handleCustomTopInventoryClick(Player player, int rawSlot, InventoryView view, ItemStack item) {
        if (rawSlot != view.getTopInventory().getSize() - 1) return false;

        CustomLadder custom = profile.getSelectedCustomLadder();
        if (custom != null) selectLadder(player, custom);
        return true;
    }

    @Override
    protected void onLadderClick(Player player, NormalLadder ladder) {
        selectLadder(player, ladder);
    }

    private void selectLadder(Player player, Ladder ladder) {
        if (ladder instanceof NormalLadder normalLadder) {
            if (!normalLadder.isEnabled() || !normalLadder.getMatchTypes().contains(MatchType.DUEL)) {
                Common.sendLang(player, "LADDER.SELECTOR.LADDER-NOT-AVAILABLE");
                update(true);
                return;
            } else if (normalLadder.isFrozen()) {
                Common.sendLang(player, "LADDER.SELECTOR.LADDER-FROZEN");
                return;
            }
        } else if (ladder instanceof CustomLadder) {
            if (!ladder.isEnabled()) {
                Common.sendLang(player, "LADDER.SELECTOR.CUSTOM-LADDER-NOT-READY");
                return;
            } else if (!ladder.getMatchTypes().contains(MatchType.DUEL)) {
                Common.sendLang(player, "LADDER.SELECTOR.CUSTOM-LADDER-CANT-PLAY-MATCHTYPE");
                return;
            }
        }

        /*
         * Duel games ladder selector
         */
        if (player.hasPermission("zpp.duel.selectarena")) {
            new ArenaSelectorGui(ladder, MatchType.DUEL, this).open(player);
        } else if (player.hasPermission("zpp.duel.selectrounds")
                || DuelSettingsGui.canOpen(player, MatchType.DUEL, ladder)) {
            new DuelRoundSelectorGui(MatchType.DUEL, ladder, null, this, null).open(player);
        } else {
            Player target = DuelManager.getInstance().getPendingRequestTarget().get(player);
            if (target != null && target.isOnline()) {
                DuelRequest request = new DuelRequest(player, target, ladder, null, ladder.getRounds());
                DuelManager.getInstance().sendRequest(request);
            } else {
                Common.sendLang(player, "LADDER.SELECTOR.DUEL.TARGET-LEFT");
                player.closeInventory();
            }
        }
    }
}
