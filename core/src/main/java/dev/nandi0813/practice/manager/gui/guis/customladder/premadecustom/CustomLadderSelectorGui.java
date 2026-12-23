package dev.nandi0813.practice.manager.gui.guis.customladder.premadecustom;

import dev.nandi0813.practice.manager.fight.match.enums.WeightClass;
import dev.nandi0813.practice.manager.gui.GUIItem;
import dev.nandi0813.practice.manager.gui.GUIType;
import dev.nandi0813.practice.manager.gui.guis.queue.QueueSelectorGui;
import dev.nandi0813.practice.manager.ladder.abstraction.normal.NormalLadder;
import dev.nandi0813.practice.manager.ladder.enums.WeightClassType;
import dev.nandi0813.practice.manager.profile.Profile;
import dev.nandi0813.practice.manager.profile.ProfileManager;
import dev.nandi0813.practice.manager.profile.enums.ProfileStatus;
import dev.nandi0813.practice.manager.queue.QueueModes;
import dev.nandi0813.practice.util.Common;
import org.bukkit.entity.Player;

public class CustomLadderSelectorGui extends QueueSelectorGui {

    public CustomLadderSelectorGui() {
        super(GUIType.CustomLadder_Selector);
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
        return "GUIS.KIT-EDITOR.LADDER-SELECTOR";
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
    protected boolean showDisabledLadders() {
        return false;
    }

    @Override
    protected boolean showLiveQueueData() {
        return false;
    }

    @Override
    protected boolean isQuickMatchAllowed() {
        return false;
    }

    @Override
    protected boolean shouldAppendUncategorizedLadders() {
        return true;
    }

    @Override
    protected boolean matchesRequiredType(NormalLadder ladder) {
        return true;
    }

    @Override
    protected boolean isValidLadder(NormalLadder ladder) {
        if (!QueueModes.rankedEnabled() && ladder.getWeightClass() == WeightClassType.RANKED) return false;
        return ladder.isEnabled() && ladder.isEditable();
    }

    @Override
    protected boolean acceptsClick(Player player) {
        Profile profile = ProfileManager.getInstance().getProfile(player);
        return profile != null && profile.getStatus().equals(ProfileStatus.LOBBY);
    }

    @Override
    protected void customizeLadderIcon(NormalLadder ladder, GUIItem icon) {
        icon.replace("%ladderOriginal%", ladder.getName());
    }

    @Override
    protected void onLadderClick(Player player, NormalLadder ladder) {
        if (!ladder.isEnabled() || !ladder.isEditable()) {
            Common.sendLang(
                    player, "LADDER.KIT-EDITOR.LADDER-SELECTOR.NOT-AVAILABLE", "%ladder%", ladder.getDisplayName());
            update(true);
            return;
        }

        if (ladder.isFrozen()) {
            Common.sendLang(
                    player, "LADDER.KIT-EDITOR.LADDER-SELECTOR.LADDER-FROZEN", "%ladder%", ladder.getDisplayName());
            return;
        }

        new CustomLadderSumGui(ProfileManager.getInstance().getProfile(player), ladder).open(player);
    }
}
