package dev.nandi0813.practice.manager.fight.match.util;

import dev.nandi0813.practice.manager.fight.match.Match;
import dev.nandi0813.practice.manager.fight.match.enums.MatchType;
import dev.nandi0813.practice.manager.fight.match.enums.TeamEnum;
import dev.nandi0813.practice.manager.fight.match.type.duel.Duel;
import dev.nandi0813.practice.manager.fight.util.FightPlayer;
import dev.nandi0813.practice.manager.fight.util.KitSelectionHandler;
import dev.nandi0813.practice.manager.fight.util.PlayerUtil;
import dev.nandi0813.practice.manager.ladder.abstraction.Ladder;
import dev.nandi0813.practice.manager.ladder.abstraction.normal.NormalLadder;
import dev.nandi0813.practice.manager.ladder.type.Randomizer;
import lombok.Getter;
import lombok.Setter;
import org.bukkit.entity.Player;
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

    public MatchFightPlayer(Player player, Match match) {
        super(player, match);

        this.match = match;
        this.ladder = match.getLadder();

        this.hasChosenKit = true;
        if (match.getType() != MatchType.BOT
                && this.getProfile().getAllowedCustomKits() >= 1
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
    }

    public void setChosenKit(int slot, TeamEnum team) {
        if (this.kitSelectionHandler != null) {
            this.kitSelectionHandler.selectKit(slot, team);
            this.hasChosenKit = this.kitSelectionHandler.isHasChosenKit();
        }
    }
}
