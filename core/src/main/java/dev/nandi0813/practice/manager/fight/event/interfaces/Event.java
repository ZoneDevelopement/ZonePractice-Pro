package dev.nandi0813.practice.manager.fight.event.interfaces;

import dev.nandi0813.api.Event.Event.EventEndEvent;
import dev.nandi0813.api.Event.Event.EventStartEvent;
import dev.nandi0813.api.Event.Spectate.End.EventSpectateEndEvent;
import dev.nandi0813.api.Event.Spectate.Start.EventSpectateStartEvent;
import dev.nandi0813.practice.ZonePractice;
import dev.nandi0813.practice.manager.backend.GUIFile;
import dev.nandi0813.practice.manager.backend.LanguageManager;
import dev.nandi0813.practice.manager.fight.event.EventManager;
import dev.nandi0813.practice.manager.fight.event.enums.EventStatus;
import dev.nandi0813.practice.manager.fight.event.enums.EventType;
import dev.nandi0813.practice.manager.fight.event.runnables.DurationRunnable;
import dev.nandi0813.practice.manager.fight.event.runnables.EndRunnable;
import dev.nandi0813.practice.manager.fight.event.runnables.StartRunnable;
import dev.nandi0813.practice.manager.fight.event.runnables.queue.QueueRunnable;
import dev.nandi0813.practice.manager.fight.event.util.EventUtil;
import dev.nandi0813.practice.manager.gui.GUIItem;
import dev.nandi0813.practice.manager.inventory.InventoryManager;
import dev.nandi0813.practice.manager.profile.ProfileManager;
import dev.nandi0813.practice.manager.profile.enums.ProfileStatus;
import dev.nandi0813.practice.manager.server.ServerManager;
import dev.nandi0813.practice.manager.spectator.SpectatorManager;
import dev.nandi0813.practice.util.Common;
import dev.nandi0813.practice.util.Cuboid;
import dev.nandi0813.practice.util.PermanentConfig;
import dev.nandi0813.practice.util.entityhider.PlayerHider;
import dev.nandi0813.practice.util.fightmapchange.FightChangeOptimized;
import dev.nandi0813.practice.util.interfaces.Spectatable;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import lombok.Getter;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

public abstract class Event implements Spectatable, dev.nandi0813.api.Interface.Event {

    protected static final Random random = new Random();

    protected final EventData eventData;

    @Getter
    protected final EventType type;

    /** Language section of this event type. */
    @Getter
    private final String languagePath;

    @Getter
    protected final Object starter;

    @Getter
    protected final List<Player> players;

    @Getter
    protected final FightChangeOptimized fightChange;
    // Runnable
    @Getter
    protected final QueueRunnable queueRunnable;

    @Getter
    private final List<Player> spectators;

    @Getter
    private final EndRunnable endRunnable;

    @Getter
    protected EventStatus status;

    @Getter
    protected Player winner;

    @Getter
    protected int startPlayerCount;

    public Event(final Object starter, final EventData eventData) {
        this.starter = starter;
        this.eventData = eventData;
        this.type = eventData.getType();
        this.languagePath = "COMMAND.EVENT.ARGUMENTS." + type.name();
        this.status = EventStatus.COLLECTING;

        this.players = new ArrayList<>();
        this.spectators = new ArrayList<>();
        this.fightChange = new FightChangeOptimized(this);

        this.queueRunnable = new QueueRunnable(this);
        this.endRunnable = new EndRunnable(this);
    }

    public abstract EventData getEventData();

    public void addPlayer(final Player player) throws IllegalStateException {
        if (this.players.size() >= this.eventData.getMaxPlayer()) {
            throw new IllegalStateException(LanguageManager.getString("EVENT.EVENT-FULL"));
        }

        if (!this.status.equals(EventStatus.COLLECTING)) {
            throw new IllegalStateException(LanguageManager.getString("EVENT.EVENT-ALREADY-STARTED"));
        }

        this.players.add(player);
        this.sendMessage(
                LanguageManager.getString("EVENT.PLAYER-JOINED")
                        .replace("%player%", player.getName())
                        .replace("%playerSize%", String.valueOf(players.size()))
                        .replace("%maxPlayerSize%", String.valueOf(eventData.getMaxPlayer())),
                false);

        InventoryManager.getInstance().setEventQueueInventory(player);
        ProfileManager.getInstance().getProfile(player).setStatus(ProfileStatus.QUEUE);

        if (eventData.getMinPlayer() == players.size()) {
            queueRunnable.setStarting();
        }
        if (eventData.getMaxPlayer() == players.size()) {
            queueRunnable.setStartingMaxPlayers();
        }
    }

    public void removePlayer(Player player, boolean message) {
        if (!this.players.contains(player)) {
            return;
        }

        this.players.remove(player);

        if (this.status.equals(EventStatus.COLLECTING)) {
            this.getQueueRunnable().playerLeave();

            if (message) {
                this.sendMessage(
                        LanguageManager.getString("EVENT.PLAYER-QUIT").replace("%player%", player.getName()), false);
            }

            InventoryManager.getInstance().setLobbyInventory(player, false);
        } else {
            this.killPlayer(player, false);

            if (message && !status.equals(EventStatus.END)) {
                this.sendMessage(
                        LanguageManager.getString("EVENT.PLAYER-QUIT").replace("%player%", player.getName()), true);
            }

            if (status.equals(EventStatus.START) || status.equals(EventStatus.LIVE)) {
                this.checkIfEnd();
            }

            if (player.isOnline()) {
                InventoryManager.getInstance().setLobbyInventory(player, true);
            }
        }
    }

    public abstract void killPlayer(Player player, boolean teleport);

    public boolean startQueue() {
        EventStartEvent event = new EventStartEvent(this);
        Bukkit.getPluginManager().callEvent(event);
        if (event.isCancelled()) {
            return false;
        }

        if (!this.status.equals(EventStatus.COLLECTING)) {
            return false;
        }

        this.queueRunnable.begin();
        SpectatorManager.getInstance().getSpectatorMenuGui().update();

        for (Player online : Bukkit.getOnlinePlayers()) {
            if (starter instanceof Player starterPlayer)
                Common.sendLang(
                        online,
                        "EVENT.EVENT-QUEUE-STARTED-PLAYER",
                        "%player%",
                        starterPlayer.getName(),
                        "%event%",
                        type.getName());
            else
                Common.sendLang(
                        online,
                        "EVENT.EVENT-QUEUE-STARTED-CONSOLE",
                        "%consoleName%",
                        LanguageManager.getString("CONSOLE-NAME"),
                        "%event%",
                        type.getName());
        }

        if (starter instanceof Player) {
            this.addPlayer((Player) starter);
        }

        return true;
    }

    public void stopQueue() {
        if (this.status != EventStatus.COLLECTING) {
            return;
        }

        EventEndEvent event = new EventEndEvent(this);
        Bukkit.getPluginManager().callEvent(event);
        SpectatorManager.getInstance().getSpectatorMenuGui().update();

        this.cancelAllRunnable();
        sendMessage(LanguageManager.getString("EVENT.EVENT-CANT-START-ONTIME"), false);

        for (Player player : new ArrayList<>(players)) removePlayer(player, false);

        EventManager.getInstance().getEvents().remove(this);
    }

    public void start() {
        this.status = EventStatus.START;

        for (Player player : this.players) {
            ProfileManager.getInstance().getProfile(player).setStatus(ProfileStatus.EVENT);
        }

        this.startPlayerCount = this.players.size();

        this.customStart();

        SpectatorManager.getInstance().getSpectatorMenuGui().update();
    }

    protected abstract void customStart();

    public abstract void handleStartRunnable(final StartRunnable startRunnable);

    public abstract void handleDurationRunnable(final DurationRunnable durationRunnable);

    public boolean checkIfEnd() {
        if (players.size() > 1) return false;

        if (!players.isEmpty()) this.winner = players.getFirst();
        endEvent();
        SpectatorManager.getInstance().getSpectatorMenuGui().update();
        return true;
    }

    public void endEvent() {
        if (this.status.equals(EventStatus.END)) {
            return;
        }

        Bukkit.getPluginManager().callEvent(new EventEndEvent(this));

        this.cancelAllRunnable();
        this.status = EventStatus.END;

        // On plugin disable this clears the players before the result is announced.
        if (ZonePractice.getInstance().isEnabled()) {
            this.endRunnable.begin();
        } else {
            this.endRunnable.end();
        }

        this.announceResult();
    }

    /** Sends the result and runs the winner commands. */
    protected void announceResult() {
        if (this.winner == null) {
            this.sendMessage(LanguageManager.getString(languagePath + ".NO-WINNER"), true);
            return;
        }

        this.sendMessage(getWinMessage(), true);
        this.runWinnerCommands(this.winner);
    }

    protected String getWinMessage() {
        return LanguageManager.getString(languagePath + ".WON-EVENT").replace("%winner%", winner.getName());
    }

    protected void runWinnerCommands(Player player) {
        for (String cmd : type.getWinnerCMD()) {
            ServerManager.runConsoleCommand(cmd.replace("%player%", player.getName()));
        }
    }

    public void forceEnd(final Player player) {
        if (player != null) {
            Common.sendLang(player, "COMMAND.STAFF.ARGUMENTS.FORCE-END.EVENT.PLAYER-END-MSG");
            sendMessage(
                    LanguageManager.getString("COMMAND.STAFF.ARGUMENTS.FORCE-END.EVENT.MATCH-END-MSG")
                            .replace("%player%", player.getName()),
                    true);
        }

        // Store current status before changing it
        boolean wasLive = !this.status.equals(EventStatus.COLLECTING);

        // Cancel all runnables first to prevent interference
        this.cancelAllRunnable();

        // Set status to END *before* removeAll() so that killPlayer/checkIfEnd
        // cannot re-trigger endEvent() while we are already cleaning up.
        this.status = EventStatus.END;

        // Remove all players and spectators
        this.removeAll();

        // Rollback fight changes if event was live
        if (wasLive) {
            this.getFightChange()
                    .rollback(PermanentConfig.EVENT_ROLLBACK_MAX_CHECKS, PermanentConfig.EVENT_ROLLBACK_MAX_CHANGES);
        }

        // Remove from event manager
        EventManager.getInstance().getEvents().remove(this);

        // Update spectator GUI
        SpectatorManager.getInstance().getSpectatorMenuGui().update();
    }

    public void removeAll() {
        for (Player player : new ArrayList<>(this.players)) this.removePlayer(player, false);

        for (Player spectator : new ArrayList<>(this.spectators)) this.removeSpectator(spectator);
    }

    @Override
    public void addSpectator(Player spectator, Player target, boolean teleport, boolean message) {
        Bukkit.getPluginManager().callEvent(new EventSpectateStartEvent(spectator, this));

        if (target == null && !this.players.isEmpty()) {
            target = this.players.get(random.nextInt(this.players.size()));
        }

        if (teleport) {
            if (target != null) {
                spectator.teleport(target);
            } else {
                spectator.teleport(this.getCuboid().getCenter());
            }
        }

        this.addSpectator(spectator);
        EventUtil.setEventSpectatorInventory(spectator);

        if (message && !this.status.equals(EventStatus.END)) {
            this.sendMessage(
                    LanguageManager.getString(languagePath + ".STARTED-SPECTATING")
                            .replace("%spectator%", spectator.getName()),
                    true);
        }

        for (Player eventPlayer : players) {
            PlayerHider.getInstance().hidePlayer(eventPlayer, spectator);
        }

        for (Player eventSpectator : this.spectators) {
            if (!eventSpectator.equals(spectator)) {
                PlayerHider.getInstance().hidePlayer(eventSpectator, spectator);
                PlayerHider.getInstance().hidePlayer(spectator, eventSpectator);
            }
        }
    }

    @Override
    public void removeSpectator(Player player) {
        if (!this.removeSpectatorFromList(player)) {
            return;
        }

        if (!status.equals(EventStatus.END))
            sendMessage(
                    LanguageManager.getString("EVENT.PLAYER-STOPPED-SPECTATING").replace("%player%", player.getName()),
                    true);

        InventoryManager.getInstance().setLobbyInventory(player, !status.equals(EventStatus.COLLECTING));
        SpectatorManager.getInstance().getSpectatorMenuGui().update();

        EventSpectateEndEvent event = new EventSpectateEndEvent(player, this);
        Bukkit.getPluginManager().callEvent(event);
    }

    @Override
    public boolean canDisplay() {
        switch (status) {
            case COLLECTING, END -> {
                return false;
            }
            case LIVE, START -> {
                return true;
            }
        }

        return false;
    }

    @Override
    public GUIItem getSpectatorMenuItem() {
        return GUIFile.getGuiItem("GUIS.SPECTATOR-MENU.ICONS.EVENT-ICON")
                .setBaseItem(eventData.getIcon().get())
                .replace("%event_type%", type.getName())
                .replace("%event_duration%", this.getDurationRunnable().getFormattedTime())
                .replace("%players%", String.valueOf(players.size()))
                .replace("%spectators%", String.valueOf(spectators.size()));
    }

    @Override
    public boolean isBuild() {
        return false;
    }

    @Override
    public Cuboid getCuboid() {
        return eventData.getCuboid();
    }

    @Override
    public void sendMessage(final String message, final boolean spectator) {
        for (Player player : players) Common.sendMMMessage(player, message);

        if (spectator) for (Player player : spectators) Common.sendMMMessage(player, message);
    }

    @Override
    public List<Player> getActivePlayerList() {
        return this.players;
    }

    public abstract StartRunnable getStartRunnable();

    public abstract DurationRunnable getDurationRunnable();

    public void cancelAllRunnable() {
        if (this.queueRunnable != null) this.queueRunnable.cancel();
        if (this.getStartRunnable() != null) this.getStartRunnable().cancel();
        if (this.getDurationRunnable() != null) this.getDurationRunnable().cancel();
        if (this.endRunnable != null) this.endRunnable.cancel();
    }

    public boolean addSpectator(Player player) {
        SpectatorManager.getInstance().getSpectators().put(player, this);

        if (this.spectators.contains(player)) return false;

        this.spectators.add(player);

        return true;
    }

    public boolean removeSpectatorFromList(Player player) {
        if (!this.spectators.contains(player)) return false;

        this.spectators.remove(player);
        SpectatorManager.getInstance().getSpectators().remove(player);

        return true;
    }
}
