package dev.nandi0813.practice.manager.profile.rivalry;

import dev.nandi0813.api.Event.Match.MatchEndEvent;
import dev.nandi0813.practice.ZonePractice;
import dev.nandi0813.practice.manager.backend.ConfigManager;
import dev.nandi0813.practice.manager.backend.LanguageManager;
import dev.nandi0813.practice.manager.fight.match.type.duel.Duel;
import dev.nandi0813.practice.manager.profile.Profile;
import dev.nandi0813.practice.manager.profile.ProfileManager;
import dev.nandi0813.practice.util.Common;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;

public class RivalryManager implements Listener {

    private static RivalryManager instance;

    public static RivalryManager getInstance() {
        if (instance == null) instance = new RivalryManager();
        return instance;
    }

    private RivalryManager() {
        Bukkit.getPluginManager().registerEvents(this, ZonePractice.getInstance());
    }

    /** Tells the player their lifetime record against the opponent; an empty message disables it. */
    public void sendStartMessage(Player player, Player opponent) {
        if (!ConfigManager.getBoolean("MATCH-SETTINGS.RIVALRY-MESSAGE", true)) return;

        Profile profile = ProfileManager.getInstance().getProfile(player.getUniqueId());
        if (profile == null) return;

        RivalryRecord record = profile.getRivalries().get(opponent.getUniqueId());
        String message = LanguageManager.getString(record == null ? "MATCH.DUEL.RIVALRY-FIRST" : "MATCH.DUEL.RIVALRY");
        if (message == null || message.isEmpty()) return;

        message = message.replace("%opponent%", opponent.getName());
        if (record != null) {
            message = message.replace("%wins%", String.valueOf(record.getWins()))
                    .replace("%losses%", String.valueOf(record.getLosses()));
        }

        Common.sendMMMessage(player, message);
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onMatchEnd(MatchEndEvent e) {
        if (!(e.getMatch() instanceof Duel duel)) return;
        if (duel.isUnrecorded()) return;

        Player player1 = duel.getPlayer1();
        Player player2 = duel.getPlayer2();
        Player winner = duel.getMatchWinner();
        if (player1 == null || player2 == null || winner == null) return;

        Player loser = winner.equals(player1) ? player2 : winner.equals(player2) ? player1 : null;
        if (loser == null) return;

        Profile winnerProfile = ProfileManager.getInstance().getProfile(winner.getUniqueId());
        Profile loserProfile = ProfileManager.getInstance().getProfile(loser.getUniqueId());

        if (winnerProfile != null) {
            winnerProfile
                    .getRivalries()
                    .computeIfAbsent(loser.getUniqueId(), uuid -> new RivalryRecord())
                    .addWin();
        }
        if (loserProfile != null) {
            loserProfile
                    .getRivalries()
                    .computeIfAbsent(winner.getUniqueId(), uuid -> new RivalryRecord())
                    .addLoss();
        }
    }
}
