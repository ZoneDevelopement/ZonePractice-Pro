package dev.nandi0813.practice.manager.fight.match.runnable.round;

import dev.nandi0813.practice.ZonePractice;
import dev.nandi0813.practice.manager.backend.ConfigManager;
import dev.nandi0813.practice.manager.backend.LanguageManager;
import dev.nandi0813.practice.manager.fight.match.Match;
import dev.nandi0813.practice.manager.fight.match.Round;
import dev.nandi0813.practice.manager.fight.match.enums.MatchStatus;
import dev.nandi0813.practice.manager.fight.match.enums.MatchType;
import dev.nandi0813.practice.manager.fight.match.enums.RoundStatus;
import dev.nandi0813.practice.manager.fight.match.util.TitleUtil;
import dev.nandi0813.practice.manager.ladder.abstraction.Ladder;
import dev.nandi0813.practice.manager.ladder.type.GhastPvp;
import dev.nandi0813.practice.manager.server.sound.SoundManager;
import dev.nandi0813.practice.manager.server.sound.SoundType;
import dev.nandi0813.practice.manager.spectator.SpectatorManager;
import dev.nandi0813.practice.util.Common;
import dev.nandi0813.practice.util.StringUtil;
import java.util.Collection;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import lombok.Getter;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitRunnable;

public class RoundStartRunnable extends BukkitRunnable {

    private final Match match;
    private final Round round;
    private final Set<UUID> skipVotes = new HashSet<>();

    @Getter
    private int seconds;

    @Getter
    private boolean running = false;

    public RoundStartRunnable(Round round) {
        this.round = round;
        this.match = round.getMatch();

        Ladder ladder = match.getLadder();

        if (this.round.getRoundNumber() == 1 || ladder.isMultiRoundStartCountdown())
            this.seconds = match.getEffectiveStartCountdown();
        else this.seconds = 0;
    }

    @Override
    public void run() {
        String path = "MATCH." + match.getType().getPathName();
        String message;

        if (this.seconds == 0) {
            this.cancel();

            this.round.setRoundStatus(RoundStatus.LIVE);
            this.round.beginRunnable();
            this.match.getGateController().open();
            if (match.getLadder() instanceof GhastPvp ghastPvp) ghastPvp.removePlatforms(round);

            // Show "FIGHT!" title when countdown finishes
            if (match.getLadder().isCountdownTitles()) {
                TitleUtil.sendTitleToAll(
                        match.getPeople(),
                        Common.deserializeMiniMessage(LanguageManager.getString("MATCH.START-TITLES.FIGHT")),
                        100,
                        1000,
                        200);
            }

            if (this.round.getRoundNumber() == 1) {
                message = StringUtil.replaceSecondString(
                        LanguageManager.getString(path + ".START.MATCH-STARTED"), seconds);
                this.match.setStatus(MatchStatus.LIVE);
                SpectatorManager.getInstance().getSpectatorMenuGui().update();
            } else
                message = StringUtil.replaceSecondString(
                        LanguageManager.getString(path + ".START.ROUND-STARTED"), seconds);

            SoundManager.getInstance().getSound(SoundType.MATCH_STARTED).play(match.getPeople());
        } else {
            this.match.getGateController().refresh();

            // Show countdown number as title
            if (match.getLadder().isCountdownTitles()
                    && this.seconds <= ConfigManager.getInt("MATCH-SETTINGS.TITLE.START-COUNTDOWN-FROM", 3)
                    && this.seconds > 0) {
                TitleUtil.sendTitleToAll(
                        match.getPeople(),
                        Common.deserializeMiniMessage(LanguageManager.getString("MATCH.START-TITLES.COUNTDOWN")
                                .replace("%remaining%", String.valueOf(seconds))),
                        100,
                        800,
                        100);
            }

            if (round.getRoundNumber() == 1)
                message = StringUtil.replaceSecondString(
                        LanguageManager.getString(path + ".START.MATCH-STARTING"), seconds);
            else
                message = StringUtil.replaceSecondString(
                        LanguageManager.getString(path + ".START.ROUND-STARTING"), seconds);

            this.seconds--;

            SoundManager.getInstance().getSound(SoundType.MATCH_START_COUNTDOWN).play(match.getPeople());
        }

        this.match.sendMessage(message, true);
    }

    public RoundStartRunnable begin() {
        this.round.setRoundStatus(RoundStatus.START);

        running = true;
        long initialDelay = this.seconds > 0
                ? (match.getLadder().isMultiRoundStartCountdown() || round.getRoundNumber() == 1 ? 20L : 0L)
                : (round.getRoundNumber() == 1 ? 1L : 0L);
        this.runTaskTimer(ZonePractice.getInstance(), initialDelay, 20L);

        if (ConfigManager.getBoolean("MATCH-SETTINGS.SNEAK-TO-SKIP-COUNTDOWN", true)
                && seconds > 1
                && match.getType() != MatchType.BOT
                && match.getPlayers().size() > 1)
            match.sendMessage(LanguageManager.getString("MATCH.COUNTDOWN-SKIP.HINT"), false);

        return this;
    }

    public void voteSkip(Player player) {
        if (!running || seconds <= 1 || !match.getPlayers().contains(player)) return;
        if (!skipVotes.add(player.getUniqueId())) return;

        int needed = match.getPlayers().size();
        if (allVoted(skipVotes, match.getPlayers())) {
            seconds = 0;
            match.sendMessage(LanguageManager.getString("MATCH.COUNTDOWN-SKIP.SKIPPED"), true);
        } else {
            long votes = match.getPlayers().stream()
                    .filter(p -> skipVotes.contains(p.getUniqueId()))
                    .count();
            match.sendMessage(
                    LanguageManager.getString("MATCH.COUNTDOWN-SKIP.VOTE")
                            .replace("%player%", player.getName())
                            .replace("%votes%", String.valueOf(votes))
                            .replace("%needed%", String.valueOf(needed)),
                    true);
        }
    }

    static boolean allVoted(Set<UUID> votes, Collection<Player> players) {
        return !players.isEmpty() && players.stream().allMatch(p -> votes.contains(p.getUniqueId()));
    }

    @Override
    public synchronized void cancel() {
        if (!running) return;

        Bukkit.getScheduler().cancelTask(this.getTaskId());
        running = false;
    }
}
