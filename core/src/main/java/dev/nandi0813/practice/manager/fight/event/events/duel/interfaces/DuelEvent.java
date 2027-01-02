package dev.nandi0813.practice.manager.fight.event.events.duel.interfaces;

import dev.nandi0813.api.Event.Spectate.Start.EventSpectateStartEvent;
import dev.nandi0813.practice.manager.backend.LanguageManager;
import dev.nandi0813.practice.manager.fight.event.EventManager;
import dev.nandi0813.practice.manager.fight.event.enums.EventStatus;
import dev.nandi0813.practice.manager.fight.event.interfaces.RoundEvent;
import dev.nandi0813.practice.manager.fight.event.runnables.DurationRunnable;
import dev.nandi0813.practice.manager.fight.event.runnables.StartRunnable;
import dev.nandi0813.practice.manager.fight.event.util.EventUtil;
import dev.nandi0813.practice.manager.server.sound.SoundEffect;
import dev.nandi0813.practice.manager.server.sound.SoundManager;
import dev.nandi0813.practice.manager.server.sound.SoundType;
import dev.nandi0813.practice.util.PermanentConfig;
import dev.nandi0813.practice.util.StringUtil;
import dev.nandi0813.practice.util.entityhider.PlayerHider;
import dev.nandi0813.practice.util.playerutil.PlayerUtil;
import java.util.*;
import lombok.Getter;
import lombok.Setter;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.Player;

@Getter
public abstract class DuelEvent extends RoundEvent {

    private final List<DuelFight> fights = new ArrayList<>();
    private final Map<Player, Player> spectating = new HashMap<>();

    @Setter
    private int round;

    public DuelEvent(Object starter, DuelEventData eventData) {
        super(starter, eventData);
    }

    @Override
    protected void customStart() {
        this.startNextRound();
    }

    protected void startNextRound() {
        // An early-ended round leaves its duration timer running; drop it so the next round gets a fresh one.
        this.getDurationRunnable().cancel();
        if (this.round == 0) {
            beginNextRound();
            return;
        }

        // The next round starts only on a restored map; a map that could not be restored ends the event.
        this.fightChange.rollback(
                PermanentConfig.EVENT_ROLLBACK_MAX_CHECKS,
                PermanentConfig.EVENT_ROLLBACK_MAX_CHANGES,
                () -> {
                    if (this.status == EventStatus.END) return;
                    // Players who left while the map was restoring can leave fewer than two.
                    if (this.checkIfEnd()) this.endEvent();
                    else beginNextRound();
                },
                () -> forceEnd(null));
    }

    private void beginNextRound() {
        this.round++;

        Player leftPlayer = this.drawFights();
        sendMessage(
                LanguageManager.getString(getLanguagePath() + ".ROUND-DRAWN").replace("%round%", String.valueOf(round)),
                true);

        for (DuelFight fight : fights) {
            Player player1 = fight.getPlayers().get(0);
            Player player2 = fight.getPlayers().get(1);

            for (Player eventPlayer : players) {
                if (player1 != eventPlayer && player2 != eventPlayer) {
                    PlayerHider.getInstance().hidePlayer(player1, eventPlayer);
                    PlayerHider.getInstance().hidePlayer(player2, eventPlayer);
                }

                if (eventPlayer != leftPlayer) PlayerUtil.setFightPlayer(eventPlayer);
            }

            PlayerHider.getInstance().showPlayer(player1, player2);
            PlayerHider.getInstance().showPlayer(player2, player1);

            this.teleport(player1, this.getEventData().getLocation1());
            this.teleport(player2, this.getEventData().getLocation2());
        }

        Set<Player> spectatorsToRefresh = new LinkedHashSet<>(this.getSpectators());
        if (leftPlayer != null) {
            this.sendMessage(
                    LanguageManager.getString(getLanguagePath() + ".PLAYER-OUT-OF-ROUND")
                            .replace("%player%", leftPlayer.getName()),
                    true);
            spectatorsToRefresh.add(leftPlayer);
        }

        for (Player spectator : spectatorsToRefresh) {
            Player target = this.spectating.get(spectator);
            if (target != null && !this.isInFight(target)) {
                target = null;
            }

            if (target == null) {
                target = this.getRandomFightPlayer();
            }

            this.addSpectator(spectator, target, true, false);
        }

        // Set the status to start, countdown until the match is live.
        this.status = EventStatus.START;
        this.getStartRunnable().begin();
    }

    public abstract void teleport(final Player player, final Location location);

    @Override
    public void handleStartRunnable(StartRunnable startRunnable) {
        int seconds = startRunnable.getSeconds();

        if (seconds == 0) {
            this.sendEventStartFightTitle();
            startRunnable.cancel();

            this.getDurationRunnable().begin();
            this.status = EventStatus.LIVE;
        } else {
            int titleCountdownFrom = dev.nandi0813.practice.manager.backend.ConfigManager.getInt(
                    "MATCH-SETTINGS.TITLE.START-COUNTDOWN-FROM", 5);
            if (seconds <= titleCountdownFrom) {
                this.sendEventStartCountdownTitle(seconds);
            }

            if (seconds <= 5) {
                this.sendMessage(
                        StringUtil.replaceSecondString(
                                LanguageManager.getString(getLanguagePath() + ".ROUND-STARTING"), seconds),
                        true);

                SoundEffect sound = SoundManager.getInstance().getSound(SoundType.EVENT_START_COUNTDOWN);
                if (sound != null) sound.play(this.getPlayers());
            }

            startRunnable.decreaseTime();
        }
    }

    private void sendEventStartCountdownTitle(int seconds) {
        String countdownTitle = LanguageManager.getString("MATCH.START-TITLES.COUNTDOWN")
                .replace("%remaining%", String.valueOf(seconds));
        for (Player recipient : this.getTitleRecipients()) {
            EventManager.getInstance().sendRawEventTitle(recipient, countdownTitle, "");
        }
    }

    private void sendEventStartFightTitle() {
        String fightTitle = LanguageManager.getString("MATCH.START-TITLES.FIGHT");
        for (Player recipient : this.getTitleRecipients()) {
            EventManager.getInstance().sendRawEventTitle(recipient, fightTitle, "");
        }
    }

    private List<Player> getTitleRecipients() {
        Set<Player> recipients = new LinkedHashSet<>();
        recipients.addAll(this.players);
        recipients.addAll(this.getSpectators());
        return new ArrayList<>(recipients);
    }

    @Override
    public void handleDurationRunnable(DurationRunnable durationRunnable) {
        int seconds = durationRunnable.getSeconds();

        if (seconds == 0) {
            durationRunnable.cancel();

            if (!this.status.equals(EventStatus.END)) {
                List<DuelFight> fights = new ArrayList<>(this.fights);
                for (DuelFight fight : fights) fight.endFight(null);
            }
        } else {
            if (seconds <= 5 || seconds == 30 || seconds == 60)
                sendMessage(
                        StringUtil.replaceSecondString(
                                LanguageManager.getString(getLanguagePath() + ".ROUND-ENDING"), seconds),
                        true);

            durationRunnable.decreaseTime();
        }
    }

    @Override
    public void killPlayer(Player player, boolean teleport) {
        DuelFight duelFight = this.getFight(player);
        if (duelFight != null) {
            duelFight.endFight(player);
        }
    }

    @Override
    public boolean checkIfEnd() {
        if (!this.fights.isEmpty()) {
            return false;
        }

        if (players.size() == 1) {
            this.winner = players.getFirst();
            return true;
        }

        return players.isEmpty();
    }

    @Override
    public DuelEventData getEventData() {
        return (DuelEventData) eventData;
    }

    public boolean isInFight(Player player) {
        for (DuelFight fight : fights) if (fight.getPlayers().contains(player)) return true;
        return false;
    }

    public DuelFight getFight(Player player) {
        for (DuelFight fight : fights) if (fight.getPlayers().contains(player)) return fight;
        return null;
    }

    public Player getRandomFightPlayer() {
        for (DuelFight fight : this.fights) {
            if (!fight.getPlayers().isEmpty()) {
                return fight.getPlayers().getFirst();
            }
        }
        return null;
    }

    /** Pairs up the players and returns the one left without an opponent, or null. */
    private Player drawFights() {
        fights.clear();
        Collections.shuffle(players);

        for (Player player : players) {
            if (!isInFight(player)) {
                List<Player> notInFight = new ArrayList<>();
                for (Player enemy : players) {
                    if (player != enemy && !isInFight(enemy)) notInFight.add(enemy);
                }

                if (notInFight.isEmpty()) {
                    return player;
                }

                Player enemy = notInFight.get(random.nextInt(notInFight.size()));

                List<Player> fightPlayers = new ArrayList<>();
                fightPlayers.add(player);
                fightPlayers.add(enemy);

                fights.add(new DuelFight(this, fightPlayers));
            }
        }

        return null;
    }

    @Override
    public void addSpectator(Player spectator, Player target, boolean teleport, boolean message) {
        if (!players.contains(spectator)) {
            EventSpectateStartEvent event = new EventSpectateStartEvent(spectator, this);
            Bukkit.getPluginManager().callEvent(event);
        }

        Player resolvedTarget = target;
        if (resolvedTarget != null && !this.isInFight(resolvedTarget)) {
            resolvedTarget = null;
        }

        if (resolvedTarget == null) {
            resolvedTarget = this.getRandomFightPlayer();
        }

        DuelFight fight = resolvedTarget != null ? this.getFight(resolvedTarget) : null;

        Player previousTarget = this.spectating.get(spectator);
        if (previousTarget != null) {
            DuelFight previousFight = this.getFight(previousTarget);
            if (previousFight != null) {
                previousFight.getSpectators().remove(spectator);
            }
        }

        if (fight == null) {
            this.spectating.remove(spectator);

            if (teleport) {
                spectator.teleport(eventData.getCuboid().getCenter());
            }

            if (players.contains(spectator)) {
                PlayerUtil.clearPlayer(spectator, true, true, false);
            } else {
                this.addSpectator(spectator);
                EventUtil.setEventSpectatorInventory(spectator);
            }

            return;
        }

        this.spectating.put(spectator, resolvedTarget);

        // Teleport the player to the spectator location.
        spectator.teleport(resolvedTarget);

        if (players.contains(spectator)) {
            PlayerUtil.clearPlayer(spectator, true, true, false);
        } else {
            this.addSpectator(spectator);
            fight.getSpectators().add(spectator);

            EventUtil.setEventSpectatorInventory(spectator);

            if (message && !this.status.equals(EventStatus.END)) {
                sendMessage(
                        LanguageManager.getString(getLanguagePath() + ".STARTED-SPECTATING")
                                .replace("%spectator%", spectator.getName()),
                        true);
            }
        }

        for (Player eventPlayer : players) {
            PlayerHider.getInstance().hidePlayer(eventPlayer, spectator);

            if (fight.getPlayers().contains(eventPlayer))
                PlayerHider.getInstance().showPlayer(spectator, eventPlayer);
            else PlayerHider.getInstance().hidePlayer(spectator, eventPlayer);
        }
    }

    @Override
    public void removeSpectator(Player player) {
        Player previousTarget = this.spectating.remove(player);
        if (previousTarget != null) {
            DuelFight previousFight = this.getFight(previousTarget);
            if (previousFight != null) {
                previousFight.getSpectators().remove(player);
            }
        }

        super.removeSpectator(player);
    }
}
