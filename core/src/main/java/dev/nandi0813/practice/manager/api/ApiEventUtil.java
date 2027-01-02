package dev.nandi0813.practice.manager.api;

import dev.nandi0813.api.Enum.FightType;
import dev.nandi0813.api.Enum.PlayerState;
import dev.nandi0813.api.Event.EloChangeEvent;
import dev.nandi0813.api.Event.EloGainEvent;
import dev.nandi0813.api.Event.KitAppliedEvent;
import dev.nandi0813.api.Event.PlayerStateChangeEvent;
import dev.nandi0813.practice.manager.fight.event.EventManager;
import dev.nandi0813.practice.manager.fight.event.interfaces.Event;
import dev.nandi0813.practice.manager.fight.ffa.FFAManager;
import dev.nandi0813.practice.manager.fight.ffa.game.FFA;
import dev.nandi0813.practice.manager.fight.match.Match;
import dev.nandi0813.practice.manager.fight.match.MatchManager;
import dev.nandi0813.practice.manager.ladder.abstraction.normal.NormalLadder;
import dev.nandi0813.practice.manager.profile.Profile;
import dev.nandi0813.practice.manager.profile.enums.ProfileStatus;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

public enum ApiEventUtil {
    ;

    public static PlayerState toPlayerState(ProfileStatus status) {
        if (status == null) return PlayerState.UNKNOWN;

        return switch (status) {
            case OFFLINE -> PlayerState.OFFLINE;
            case LOBBY -> PlayerState.LOBBY;
            case EDITOR -> PlayerState.EDITOR;
            case CUSTOM_EDITOR -> PlayerState.CUSTOM_EDITOR;
            case QUEUE -> PlayerState.QUEUE;
            case MATCH -> PlayerState.MATCH;
            case FFA -> PlayerState.FFA;
            case EVENT -> PlayerState.EVENT;
            case SPECTATE -> PlayerState.SPECTATE;
            case STAFF_MODE -> PlayerState.STAFF_MODE;
        };
    }

    public static void callPlayerStateChange(Profile profile, ProfileStatus previous, ProfileStatus current) {
        if (previous == current) return;

        Bukkit.getPluginManager()
                .callEvent(new PlayerStateChangeEvent(
                        profile.getUuid(),
                        profile.getPlayer().getPlayer(),
                        toPlayerState(previous),
                        toPlayerState(current)));
    }

    public static void callKitApplied(Player player) {
        Match match = MatchManager.getInstance().getLiveMatchByPlayer(player);
        if (match != null) {
            Bukkit.getPluginManager()
                    .callEvent(new KitAppliedEvent(
                            player, FightType.MATCH, match, match.getLadder().getName()));
            return;
        }

        FFA ffa = FFAManager.getInstance().getFFAByPlayer(player);
        if (ffa != null) {
            NormalLadder ladder = ffa.getPlayers().get(player);
            Bukkit.getPluginManager()
                    .callEvent(
                            new KitAppliedEvent(player, FightType.FFA, ffa, ladder != null ? ladder.getName() : null));
            return;
        }

        Event event = EventManager.getInstance().getEventByPlayer(player);
        if (event != null) {
            Bukkit.getPluginManager().callEvent(new KitAppliedEvent(player, FightType.EVENT, event, null));
        }
    }

    /** Lets addons change the elo a ranked winner gains; returns the final gain. */
    public static int callEloGain(dev.nandi0813.api.Interface.Match match, Player winner, String ladderName, int gain) {
        if (gain <= 0) return gain;

        EloGainEvent event = new EloGainEvent(match, winner, ladderName, gain);
        Bukkit.getPluginManager().callEvent(event);
        return event.getGain();
    }

    public static void callEloChange(
            Profile profile, String ladderName, int oldElo, int newElo, dev.nandi0813.api.Interface.Match match) {
        Player player = profile.getPlayer().getPlayer();
        if (player == null || oldElo == newElo) return;

        Bukkit.getPluginManager().callEvent(new EloChangeEvent(player, ladderName, oldElo, newElo, match));
    }
}
