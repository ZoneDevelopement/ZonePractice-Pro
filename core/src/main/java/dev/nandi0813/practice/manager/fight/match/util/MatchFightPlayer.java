package dev.nandi0813.practice.manager.fight.match.util;

import dev.nandi0813.practice.ZonePractice;
import dev.nandi0813.practice.manager.backend.LanguageManager;
import dev.nandi0813.practice.manager.fight.match.Match;
import dev.nandi0813.practice.manager.fight.match.enums.TeamEnum;
import dev.nandi0813.practice.manager.fight.match.type.duel.Duel;
import dev.nandi0813.practice.manager.fight.util.FightPlayer;
import dev.nandi0813.practice.manager.fight.util.KitSelectionHandler;
import dev.nandi0813.practice.manager.fight.util.PlayerUtil;
import dev.nandi0813.practice.manager.ladder.abstraction.Ladder;
import dev.nandi0813.practice.manager.ladder.abstraction.normal.NormalLadder;
import dev.nandi0813.practice.manager.ladder.type.Randomizer;
import dev.nandi0813.practice.manager.ladder.util.LadderUtil;
import dev.nandi0813.practice.util.InventoryUtil;
import dev.nandi0813.practice.util.KitData;
import lombok.Getter;
import lombok.Setter;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.Nullable;

public class MatchFightPlayer extends FightPlayer {

    private final Match match;
    private final Ladder ladder;

    @Getter
    private boolean hasChosenKit;

    private KitSelectionHandler kitSelectionHandler;

    /** Randomizer only: the ladder whose default kit this player got this round. */
    @Getter
    @Setter
    private @Nullable NormalLadder rolledLadder;

    /** The ender chest this player opens this round, null when the kit ladder has none. */
    @Getter
    private @Nullable Inventory enderChest;

    public MatchFightPlayer(Player player, Match match) {
        super(player, match);

        this.match = match;
        this.ladder = match.getLadder();

        this.hasChosenKit = true;
        if (this.getProfile().getAllowedCustomKits() >= 1
                && ladder instanceof NormalLadder
                && !(ladder instanceof Randomizer)) {
            this.kitSelectionHandler = new KitSelectionHandler(player, getProfile(), ladder);
            this.hasChosenKit = this.kitSelectionHandler.isHasChosenKit();
            this.loadKits();
        }
    }

    public void loadKits() {
        if (this.kitSelectionHandler != null) {
            this.kitSelectionHandler.loadKitsForRanked(match instanceof Duel duel && duel.isRanked());
            this.hasChosenKit = this.kitSelectionHandler.isHasChosenKit();
        }
    }

    /** The ladder whose kit and effects this player gets. */
    public Ladder getKitLadder() {
        return rolledLadder != null ? rolledLadder : ladder;
    }

    public void setKitChooserOrKit(TeamEnum team) {
        if (this.kitSelectionHandler != null) {
            this.kitSelectionHandler.showKitChooserOrApplyKit(team);
        } else if (ladder instanceof Randomizer && rolledLadder == null) {
            PlayerUtil.clearInventory(player);
        } else {
            KitUtil.loadDefaultLadderKit(player, team, getKitLadder());
        }

        this.enderChest = createEnderChest(team);
    }

    private @Nullable Inventory createEnderChest(TeamEnum team) {
        KitData kitData = getKitLadder().getKitData();
        if (!kitData.hasEnderChest()) return null;

        Inventory inventory =
                InventoryUtil.createInventory(player, LanguageManager.getString("MATCH.ENDER-CHEST-TITLE"), 3);
        ItemStack[] items = kitData.getEnderChest().clone();
        for (int i = 0; i < items.length; i++) {
            if (items[i] == null) continue;
            items[i] = team == null ? items[i].clone() : LadderUtil.changeItemColor(items[i].clone(), team.getColor());
        }
        inventory.setContents(items);
        return inventory;
    }

    /** Adds the kit's potion effects 2 ticks later, after loading the kit has cleared the old ones. */
    public void applyKitEffectsLater() {
        Ladder kitLadder = getKitLadder();
        Bukkit.getScheduler()
                .runTaskLater(
                        ZonePractice.getInstance(),
                        () -> {
                            if (player.isOnline() && match.getPlayers().contains(player))
                                player.addPotionEffects(kitLadder.getKitData().getEffects());
                        },
                        2L);
    }

    public void setChosenKit(int slot, TeamEnum team) {
        if (this.kitSelectionHandler != null) {
            this.kitSelectionHandler.selectKit(slot, team);
            this.hasChosenKit = this.kitSelectionHandler.isHasChosenKit();
        }
    }
}
