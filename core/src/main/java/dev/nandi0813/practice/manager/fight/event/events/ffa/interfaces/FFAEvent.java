package dev.nandi0813.practice.manager.fight.event.events.ffa.interfaces;

import dev.nandi0813.practice.manager.backend.LanguageManager;
import dev.nandi0813.practice.manager.fight.event.enums.EventStatus;
import dev.nandi0813.practice.manager.fight.event.interfaces.Event;
import dev.nandi0813.practice.manager.fight.event.interfaces.EventData;
import dev.nandi0813.practice.manager.fight.event.runnables.DurationRunnable;
import dev.nandi0813.practice.manager.fight.event.runnables.StartRunnable;
import dev.nandi0813.practice.manager.fight.util.SpawnRotation;
import dev.nandi0813.practice.manager.server.sound.SoundEffect;
import dev.nandi0813.practice.manager.server.sound.SoundManager;
import dev.nandi0813.practice.manager.server.sound.SoundType;
import dev.nandi0813.practice.util.Common;
import dev.nandi0813.practice.util.StringUtil;
import dev.nandi0813.practice.util.entityhider.PlayerHider;
import lombok.Getter;
import org.bukkit.Location;
import org.bukkit.entity.Player;

public abstract class FFAEvent extends Event {

    private final SpawnRotation spawnRotation = new SpawnRotation();

    // Created once: the end screen keeps showing the time the event ended at.
    @Getter
    private final StartRunnable startRunnable;

    @Getter
    private final DurationRunnable durationRunnable;

    public FFAEvent(Object starter, EventData eventData) {
        super(starter, eventData);
        this.startRunnable = new StartRunnable(this);
        this.durationRunnable = new DurationRunnable(this);
    }

    public void teleport(final Player player) {
        // Safety check: ensure spawns list is not empty
        if (eventData.getSpawns() == null || eventData.getSpawns().isEmpty()) {
            Common.sendMMMessage(player, "<red>Error: No spawn points configured for this event!");
            return;
        }

        // Safety check: ensure player is online
        if (!player.isOnline()) {
            return;
        }

        Location spawnLocation = spawnRotation.next(eventData.getSpawns());

        // Safety check: ensure spawn location is valid
        if (spawnLocation == null || spawnLocation.getWorld() == null) {
            Common.sendMMMessage(player, "<red>Error: Invalid spawn location!");
            return;
        }

        // Teleport the player
        player.teleport(spawnLocation);

        // Load inventory after teleport
        loadInventory(player);
    }

    @Override
    protected void customStart() {
        this.status = EventStatus.START;
        this.customCustomStart(); // It has to be here because of Juggernaut.

        // Teleport players FIRST, before starting the countdown runnable
        for (Player player : this.players) {
            for (Player target : this.players) {
                if (player != target) {
                    PlayerHider.getInstance().showPlayer(player, target);
                }
            }

            this.teleport(player);
            // Disable flying to prevent players from using lobby flight settings during events
            dev.nandi0813.practice.util.playerutil.PlayerUtil.setFightPlayer(player);
        }

        // Start the countdown runnable AFTER players are teleported
        this.getStartRunnable().begin();
    }

    protected abstract void customCustomStart();

    @Override
    public void handleStartRunnable(StartRunnable startRunnable) {
        int seconds = startRunnable.getSeconds();

        if (seconds == 0) {
            startRunnable.cancel();
            this.status = EventStatus.LIVE;
            this.getDurationRunnable().begin();
        } else if (seconds % 10 == 0 || seconds <= 3) {
            sendMessage(
                    StringUtil.replaceSecondString(
                            LanguageManager.getString(getLanguagePath() + ".GAME-STARTING"), seconds),
                    true);

            SoundEffect sound = SoundManager.getInstance().getSound(SoundType.EVENT_START_COUNTDOWN);
            if (sound != null) sound.play(this.getPlayers());
        }

        startRunnable.decreaseTime();
    }

    @Override
    public void handleDurationRunnable(DurationRunnable durationRunnable) {
        if (durationRunnable.getSeconds() == 0) {
            if (!getStatus().equals(EventStatus.END)) {
                endEvent();
            } else {
                durationRunnable.cancel();
            }
        } else durationRunnable.decreaseTime();
    }

    @Override
    public void killPlayer(Player player, boolean teleport) {
        if (!this.players.contains(player)) {
            return;
        }

        this.sendMessage(
                LanguageManager.getString(getLanguagePath() + ".PLAYER-DIED")
                        .replace("%player%", player.getName())
                        .replace("%startPlayerCount%", String.valueOf(this.getStartPlayerCount()))
                        .replace("%playerCount%", String.valueOf(players.size() - 1)),
                true);

        this.players.remove(player);
        if (player.isOnline()) {
            this.addSpectator(player, null, teleport, false);
        }

        this.checkIfEnd();
    }

    protected abstract void loadInventory(Player player);
}
