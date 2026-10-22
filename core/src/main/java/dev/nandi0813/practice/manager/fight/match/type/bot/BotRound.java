package dev.nandi0813.practice.manager.fight.match.type.bot;

import dev.nandi0813.practice.manager.fight.match.Round;
import dev.nandi0813.practice.manager.fight.util.Stats.Statistic;
import dev.nandi0813.practice.manager.profile.ProfileManager;
import java.util.Set;
import java.util.UUID;
import org.bukkit.entity.Player;

public final class BotRound extends Round {

    public BotRound(BotMatch match, int roundNumber) {
        super(match, roundNumber);
        for (BotMatch.BotSlot slot : match.getSlots()) statistics.put(slot.statsId, new Statistic(slot.statsId));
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
        closeStatistics(Set.of());
    }

    public void closeStatistics(Set<UUID> dead) {
        for (Player player : getMatch().getHumans()) {
            UUID uuid = ProfileManager.getInstance().getUuids().get(player);
            Statistic statistic = statistics.get(uuid);
            if (statistic != null) statistic.end(player, dead.contains(uuid));
        }
        for (BotMatch.BotSlot slot : getMatch().getSlots()) {
            Statistic statistic = statistics.get(slot.statsId);
            Player body = slot.actor == null ? null : slot.actor.getPlayer();
            if (statistic != null) statistic.end(body, dead.contains(slot.statsId));
        }

        getMatch().clearRoundDeathCauses();
    }
}
