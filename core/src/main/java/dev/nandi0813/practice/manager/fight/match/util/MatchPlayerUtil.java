package dev.nandi0813.practice.manager.fight.match.util;

import dev.nandi0813.practice.ZonePractice;
import dev.nandi0813.practice.util.entityhider.PlayerHider;
import dev.nandi0813.practice.util.playerutil.PlayerUtil;
import java.util.List;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

public enum MatchPlayerUtil {
    ;

    public static void hidePlayerPartyGames(Player hider, List<Player> matchPlayers) {
        for (Player matchPlayer : matchPlayers) {
            if (!matchPlayer.equals(hider)) PlayerHider.getInstance().hideEliminated(matchPlayer, hider);
        }

        PlayerUtil.setFightPlayer(hider);

        dev.nandi0813.practice.manager.fight.util.PlayerUtil.setCollidesWithEntities(hider, false);
        Bukkit.getScheduler()
                .runTaskLater(
                        ZonePractice.getInstance(),
                        () -> {
                            hider.setAllowFlight(true);
                            hider.setFlying(true);
                            hider.setFireTicks(0);
                        },
                        2L);
    }
}
