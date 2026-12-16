package dev.nandi0813.practice.manager.gui.guis.customladder.premadecustom;

import dev.nandi0813.practice.manager.backend.GUIFile;
import dev.nandi0813.practice.manager.gui.GUIManager;
import dev.nandi0813.practice.manager.gui.GUIType;
import dev.nandi0813.practice.manager.gui.PagedLadderGui;
import dev.nandi0813.practice.manager.ladder.LadderManager;
import dev.nandi0813.practice.manager.ladder.abstraction.normal.NormalLadder;
import dev.nandi0813.practice.manager.ladder.enums.WeightClassType;
import dev.nandi0813.practice.manager.profile.Profile;
import dev.nandi0813.practice.manager.profile.ProfileManager;
import dev.nandi0813.practice.manager.profile.enums.ProfileStatus;
import dev.nandi0813.practice.manager.queue.QueueModes;
import dev.nandi0813.practice.util.Common;
import dev.nandi0813.practice.util.ItemCreateUtil;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

public class CustomLadderSelectorGui extends PagedLadderGui {

    public CustomLadderSelectorGui() {
        super(GUIType.CustomLadder_Selector);
        build();
    }

    @Override
    protected Collection<NormalLadder> getListedLadders() {
        List<NormalLadder> ladders = new ArrayList<>();
        for (NormalLadder ladder : LadderManager.getInstance().getLadders()) {
            if (!QueueModes.rankedEnabled() && ladder.getWeightClass() == WeightClassType.RANKED) continue;
            if (ladder.isEnabled() && ladder.isEditable()) {
                ladders.add(ladder);
            }
        }
        return ladders;
    }

    @Override
    protected String getTitle(int page) {
        return GUIFile.getString("GUIS.KIT-EDITOR.LADDER-SELECTOR.TITLE").replace("%page%", String.valueOf(page));
    }

    @Override
    protected String getConfigPath() {
        return "GUIS.KIT-EDITOR.LADDER-SELECTOR";
    }

    @Override
    protected boolean usesCategories() {
        return true;
    }

    @Override
    protected ItemStack getFirstPageLeftItem() {
        return GUIManager.getFILLER_ITEM();
    }

    @Override
    protected boolean acceptsClicks(Player player) {
        Profile profile = ProfileManager.getInstance().getProfile(player);
        return profile != null && profile.getStatus().equals(ProfileStatus.LOBBY);
    }

    @Override
    protected void onLadderClick(Player player, NormalLadder ladder, int page) {
        if (!ladder.isEnabled() || !ladder.isEditable()) {
            Common.sendLang(
                    player, "LADDER.KIT-EDITOR.LADDER-SELECTOR.NOT-AVAILABLE", "%ladder%", ladder.getDisplayName());
            update();
            return;
        }

        if (ladder.isFrozen()) {
            Common.sendLang(
                    player, "LADDER.KIT-EDITOR.LADDER-SELECTOR.LADDER-FROZEN", "%ladder%", ladder.getDisplayName());
            return;
        }

        new CustomLadderSumGui(ProfileManager.getInstance().getProfile(player), ladder).open(player);
    }

    @Override
    protected ItemStack getLadderItem(NormalLadder ladder) {
        ItemStack icon = ladder.getIcon();
        ItemMeta iconMeta = icon.getItemMeta();
        if (iconMeta != null) {
            iconMeta.displayName(Common.noItalic(
                    Common.legacyToComponent(GUIFile.getString("GUIS.KIT-EDITOR.LADDER-SELECTOR.ICONS.NAME")
                            .replace("%ladder%", ladder.getDisplayName())
                            .replace("%ladderOriginal%", ladder.getName()))));
            ItemCreateUtil.hideItemFlags(iconMeta);

            List<String> lore = new ArrayList<>();
            for (String line : GUIFile.getStringList("GUIS.KIT-EDITOR.LADDER-SELECTOR.ICONS.LORE")) {
                lore.add(line.replace("%ladder%", ladder.getDisplayName())
                        .replace("%ladderOriginal%", ladder.getName()));
            }
            iconMeta.lore(
                    Common.noItalic(lore.stream().map(Common::legacyToComponent).toList()));
            icon.setItemMeta(iconMeta);
        }
        return icon;
    }
}
