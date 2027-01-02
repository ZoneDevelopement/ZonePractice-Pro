package dev.nandi0813.practice.manager.gui.setup.hologram;

import dev.nandi0813.practice.manager.backend.GUIFile;
import dev.nandi0813.practice.manager.fight.match.enums.MatchType;
import dev.nandi0813.practice.manager.gui.GUIType;
import dev.nandi0813.practice.manager.gui.PagedLadderGui;
import dev.nandi0813.practice.manager.ladder.LadderManager;
import dev.nandi0813.practice.manager.ladder.abstraction.Ladder;
import dev.nandi0813.practice.manager.ladder.abstraction.normal.NormalLadder;
import dev.nandi0813.practice.manager.leaderboard.hologram.Hologram;
import dev.nandi0813.practice.manager.leaderboard.hologram.holograms.LadderDynamicHologram;
import dev.nandi0813.practice.manager.leaderboard.hologram.holograms.LadderStaticHologram;
import dev.nandi0813.practice.util.Common;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import lombok.Getter;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.ItemStack;

@Getter
public class LadderGui extends PagedLadderGui {

    private final Hologram hologram;

    public LadderGui(Hologram hologram) {
        super(GUIType.Hologram_Ladder);
        this.hologram = hologram;

        build();
    }

    @Override
    public void update() {
        if (hologram.getHologramType() != null) super.update();
    }

    @Override
    protected Collection<NormalLadder> getListedLadders() {
        List<NormalLadder> ladders = new ArrayList<>();
        for (NormalLadder ladder : LadderManager.getInstance().getLadders()) {
            if (ladder.isEnabled() && ladder.getMatchTypes().contains(MatchType.DUEL)) {
                if (hologram instanceof LadderDynamicHologram dynamicHologram) {
                    if (dynamicHologram.getLeaderboardType().isRankedRelated() && !ladder.isRanked()) {
                        continue;
                    }
                }
                ladders.add(ladder);
            }
        }
        return ladders;
    }

    @Override
    protected String getTitle(int page) {
        return GUIFile.getString("GUIS.SETUP.HOLOGRAM.HOLOGRAM-LADDERS.TITLE")
                .replace("%hologram%", hologram.getName())
                .replace("%page%", String.valueOf(page));
    }

    @Override
    protected String getConfigPath() {
        return "GUIS.SETUP.HOLOGRAM.HOLOGRAM-LADDERS";
    }

    @Override
    protected ItemStack getFirstPageLeftItem() {
        return GUIFile.getGuiItem("GUIS.SETUP.HOLOGRAM.HOLOGRAM-LADDERS.ICONS.GO-BACK")
                .get();
    }

    @Override
    protected void onFirstPageBack(Player player) {
        HologramSetupManager.getInstance()
                .getHologramSetupGUIs()
                .get(hologram)
                .get(GUIType.Hologram_Main)
                .open(player);
    }

    @Override
    protected ItemStack getItem(NormalLadder ladder) {
        boolean enabled = false;
        if (hologram instanceof LadderStaticHologram staticHologram) {
            enabled = staticHologram.getLadder() == ladder;
        } else if (hologram instanceof LadderDynamicHologram dynamicHologram) {
            enabled = dynamicHologram.getLadders().contains(ladder);
        }

        return createLadderItem(ladder, enabled);
    }

    @Override
    protected void onLadderClick(Player player, NormalLadder ladder, int page, InventoryClickEvent e) {
        if (!hologram.isEnabled()) {
            if (hologram instanceof LadderStaticHologram staticHologram) {
                staticHologram.setLadder(ladder);
                staticHologram.setData();
            } else if (hologram instanceof LadderDynamicHologram dynamicHologram) {
                if (dynamicHologram.getLadders().contains(ladder))
                    dynamicHologram.getLadders().remove(ladder);
                else dynamicHologram.getLadders().add(ladder);
                dynamicHologram.setData();
            }

            update();
        } else Common.sendLang(player, "COMMAND.SETUP.HOLOGRAM.CANT-EDIT-ENABLED");
    }

    private static ItemStack createLadderItem(Ladder ladder, boolean enabled) {
        if (enabled) {
            return GUIFile.getGuiItem("GUIS.SETUP.HOLOGRAM.HOLOGRAM-LADDERS.ICONS.ENABLED-LADDER")
                    .replace("%ladder%", ladder.getName())
                    .replace("%ladderDisplayName%", ladder.getDisplayName())
                    .get();
        } else {
            return GUIFile.getGuiItem("GUIS.SETUP.HOLOGRAM.HOLOGRAM-LADDERS.ICONS.DISABLED-LADDER")
                    .replace("%ladder%", ladder.getName())
                    .replace("%ladderDisplayName%", ladder.getDisplayName())
                    .get();
        }
    }
}
