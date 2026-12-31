package dev.nandi0813.practice.manager.fight.match.type.duel;

import dev.nandi0813.practice.manager.api.ApiEventUtil;
import dev.nandi0813.practice.manager.backend.LanguageManager;
import dev.nandi0813.practice.manager.division.DivisionSeriesManager;
import dev.nandi0813.practice.manager.fight.match.Match;
import dev.nandi0813.practice.manager.fight.match.Round;
import dev.nandi0813.practice.manager.fight.match.interfaces.PlayerWinner;
import dev.nandi0813.practice.manager.fight.match.util.EndMessageUtil;
import dev.nandi0813.practice.manager.fight.match.util.MatchUtil;
import dev.nandi0813.practice.manager.fight.match.util.RewardCommandManager;
import dev.nandi0813.practice.manager.ladder.abstraction.Ladder;
import dev.nandi0813.practice.manager.ladder.abstraction.normal.NormalLadder;
import dev.nandi0813.practice.manager.profile.Profile;
import dev.nandi0813.practice.manager.profile.statistics.LadderStats;
import dev.nandi0813.practice.util.Pair;
import java.util.ArrayList;
import java.util.List;
import lombok.Getter;
import lombok.Setter;
import org.bukkit.entity.Player;

@Getter
@Setter
public class DuelRound extends Round implements PlayerWinner {

    private Player roundWinner;

    public DuelRound(Match match, int round) {
        super(match, round);
    }

    @Override
    public void sendEndMessage(boolean endMatch) {
        Duel duel = (Duel) match;
        Ladder ladder = duel.getLadder();

        if (endMatch) {
            Player matchWinner = this.getMatch().getMatchWinner();
            if (matchWinner != null) {
                Profile winnerProfile = duel.getPlayerProfiles().get(matchWinner);
                Profile loserProfile = duel.getPlayerProfiles().get(duel.getOppositePlayer(matchWinner));

                List<String> rankedExtension = new ArrayList<>();
                if (ladder instanceof NormalLadder normalLadder && duel.isStatsEnabled()) {

                    LadderStats wLadderStats = winnerProfile.getStats().getLadderStat(normalLadder);
                    wLadderStats.increaseWins(duel.isRanked());
                    winnerProfile.getStats().increaseWinStreak(normalLadder, duel.isRanked());

                    LadderStats lLadderStats = loserProfile.getStats().getLadderStat(normalLadder);
                    lLadderStats.increaseLosses(duel.isRanked());
                    loserProfile.getStats().increaseLoseStreak(normalLadder, duel.isRanked());

                    if (duel.isRanked()) {
                        Pair<Integer, Integer> eloChanges =
                                MatchUtil.getEloChange(wLadderStats.getElo(), lLadderStats.getElo());
                        int winnerEloChange = eloChanges.getFirst();
                        int loserEloChange = Math.abs(eloChanges.getSecond());

                        int winnerDelta = DivisionSeriesManager.getInstance()
                                .adjust(winnerProfile, normalLadder, winnerEloChange, true);
                        winnerDelta = ApiEventUtil.callEloGain(duel, matchWinner, normalLadder.getName(), winnerDelta);
                        int loserDelta = DivisionSeriesManager.getInstance()
                                .adjust(loserProfile, normalLadder, -loserEloChange, false);

                        int winnerOldElo = wLadderStats.getElo();
                        if (winnerDelta >= 0) wLadderStats.increaseElo(winnerDelta);
                        else wLadderStats.decreaseElo(-winnerDelta);

                        int loserOldElo = lLadderStats.getElo();
                        if (loserDelta <= 0) lLadderStats.decreaseElo(-loserDelta);
                        else lLadderStats.increaseElo(loserDelta);

                        ApiEventUtil.callEloChange(
                                winnerProfile, normalLadder.getName(), winnerOldElo, wLadderStats.getElo(), duel);
                        ApiEventUtil.callEloChange(
                                loserProfile, normalLadder.getName(), loserOldElo, lLadderStats.getElo(), duel);

                        for (String reLine : LanguageManager.getList("MATCH.DUEL.MATCH-END.RANKED-EXTENSION")) {
                            rankedExtension.add(reLine.replace("%winner%", matchWinner.getName())
                                    .replace(
                                            "%loser%",
                                            duel.getOppositePlayer(matchWinner).getName())
                                    .replace("%eloChange%", String.valueOf(winnerDelta))
                                    .replace("%winnerEloChange%", String.valueOf(winnerDelta))
                                    .replace("%loserEloChange%", String.valueOf(Math.abs(loserDelta)))
                                    .replace("%winnerNewElo%", String.valueOf(wLadderStats.getElo()))
                                    .replace("%loserNewElo%", String.valueOf(lLadderStats.getElo()))
                                    .replace("%winnerOldElo%", String.valueOf(winnerOldElo))
                                    .replace("%loserOldElo%", String.valueOf(loserOldElo)));
                        }
                    }
                }

                for (String message : EndMessageUtil.getEndMessage(duel, rankedExtension))
                    duel.sendMessage(message, true);

                if (duel.isStatsEnabled()) RewardCommandManager.getInstance().executeCommands(duel, duel.isRanked());
            } else {
                for (String line : LanguageManager.getList("MATCH.DUEL.MATCH-END-DRAW")) duel.sendMessage(line, true);
            }
        } else {
            if (roundWinner != null) {
                for (String line : LanguageManager.getList("MATCH.DUEL.MATCH-END-ROUND"))
                    duel.sendMessage(
                            line.replace("%player%", roundWinner.getName())
                                    .replace(
                                            "%round%",
                                            String.valueOf((match.getWinsNeeded() - duel.getWonRounds(roundWinner)))),
                            true);
            } else {
                for (String line : LanguageManager.getList("MATCH.DUEL.MATCH-END-ROUND-DRAW"))
                    duel.sendMessage(line, true);
            }
        }
    }

    @Override
    public Duel getMatch() {
        return (Duel) this.match;
    }
}
