package dev.nandi0813.practice.manager.gui.setup.ladder.laddersettings;

import dev.nandi0813.practice.manager.backend.GUIFile;
import dev.nandi0813.practice.manager.gui.GUIItem;
import dev.nandi0813.practice.manager.gui.GUIType;
import dev.nandi0813.practice.manager.gui.PagedLadderGui;
import dev.nandi0813.practice.manager.gui.setup.ladder.LadderSetupManager;
import dev.nandi0813.practice.manager.ladder.LadderManager;
import dev.nandi0813.practice.manager.ladder.abstraction.normal.NormalLadder;
import dev.nandi0813.practice.manager.ladder.type.Randomizer;
import dev.nandi0813.practice.util.Common;
import java.util.Collection;
import java.util.Locale;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.ItemStack;

public class RandomizerPoolGui extends PagedLadderGui {

    private static final String PATH = "GUIS.SETUP.LADDER.RANDOMIZER-POOL";

    private final Randomizer ladder;

    public RandomizerPoolGui(Randomizer ladder) {
        super(GUIType.Ladder_RandomizerPool);
        this.ladder = ladder;
        build();
    }

    @Override
    protected Collection<NormalLadder> getListedLadders() {
        return LadderManager.getInstance().getLadders().stream()
                .filter(Randomizer::isPoolable)
                .toList();
    }

    @Override
    protected String getTitle(int page) {
        return GUIFile.getString(PATH + ".TITLE")
                .replace("%ladder%", ladder.getName())
                .replace("%page%", String.valueOf(page));
    }

    @Override
    protected String getConfigPath() {
        return PATH;
    }

    @Override
    protected ItemStack getFirstPageLeftItem() {
        return GUIFile.getGuiItem(PATH + ".ICONS.GO-BACK").get();
    }

    @Override
    protected void onFirstPageBack(Player player) {
        LadderSetupManager.open(ladder, GUIType.Ladder_Settings, player);
    }

    @Override
    protected ItemStack getLadderItem(NormalLadder poolLadder) {
        int weight = ladder.getWeight(poolLadder);
        int total = ladder.getPoolLadders().values().stream()
                .mapToInt(Integer::intValue)
                .sum();
        String chance = weight == 0 || total == 0 ? "0" : String.format(Locale.ROOT, "%.1f", weight * 100.0 / total);

        GUIItem guiItem = GUIFile.getGuiItem(PATH + ".ICONS." + (weight > 0 ? "IN-POOL" : "NOT-IN-POOL"))
                .replace("%ladder%", poolLadder.getName())
                .replace("%type%", poolLadder.getType().getName())
                .replace("%weight%", String.valueOf(weight))
                .replace("%chance%", chance);

        if (poolLadder.getIcon() != null) guiItem.setBaseItem(poolLadder.getIcon());

        return guiItem.get();
    }

    @Override
    protected void onLadderClick(Player player, NormalLadder poolLadder, int page) {
        // Handled by the click-aware variant.
    }

    @Override
    protected void onLadderClick(Player player, NormalLadder poolLadder, int page, InventoryClickEvent e) {
        if (ladder.isEnabled()) {
            Common.sendLang(player, "COMMAND.SETUP.LADDER.CANT-EDIT-ENABLED");
            return;
        }

        int step = e.isShiftClick() ? 10 : 1;
        if (e.isLeftClick()) ladder.setWeight(poolLadder, ladder.getWeight(poolLadder) + step);
        else if (e.isRightClick()) ladder.setWeight(poolLadder, ladder.getWeight(poolLadder) - step);
        else return;

        update();
    }
}
