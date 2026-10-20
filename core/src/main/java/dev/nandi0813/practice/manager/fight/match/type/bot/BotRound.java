package dev.nandi0813.practice.manager.fight.match.type.bot;

import dev.nandi0813.practice.manager.fight.match.Round;
import dev.nandi0813.practice.manager.fight.util.Stats.Statistic;
import dev.nandi0813.practice.manager.profile.ProfileManager;
import org.bukkit.entity.Player;

public final class BotRound extends Round {

    public BotRound(BotMatch match, int roundNumber) {
        super(match, roundNumber);
        statistics.put(match.getSessionId(), new Statistic(match.getSessionId()));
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
        closeStatistics(false, false);
    }

    public void closeStatistics(boolean humanDead, boolean botDead) {
        Statistic humanStatistic = statistics.get(
                ProfileManager.getInstance().getUuids().get(getMatch().getHuman()));
        if (humanStatistic != null) humanStatistic.end(getMatch().getHuman(), humanDead);

        Statistic botStatistic = statistics.get(getMatch().getSessionId());
        Player bot =
                getMatch().getActor() == null ? null : getMatch().getActor().getPlayer();
        if (botStatistic != null) botStatistic.end(bot, botDead);

        getMatch().clearRoundDeathCauses();
    }
}
