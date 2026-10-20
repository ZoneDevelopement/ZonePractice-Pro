package dev.nandi0813.practice.manager.fight.match.type.bot;

import dev.nandi0813.practice.manager.fight.match.Round;
import dev.nandi0813.practice.manager.fight.util.Stats.Statistic;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

public final class BotRound extends Round {

    public BotRound(BotMatch match, int roundNumber) {
        super(match, roundNumber);
    }

    @Override
    public void startRound() {
        getMatch().prepareRound(this);
    }

    @Override
    public void endRound() {
        getMatch().finishRound(false);
    }

    @Override
    public void sendEndMessage(boolean endMatch) {}

    @Override
    public BotMatch getMatch() {
        return (BotMatch) match;
    }

    @Override
    public void closeAllStatistics() {
        for (Statistic statistic : statistics.values()) {
            Player player = Bukkit.getPlayer(statistic.getUuid());
            if (player != null) statistic.end(false);
            else statistic.setSet(true);
        }
        getMatch().clearRoundDeathCauses();
    }
}
