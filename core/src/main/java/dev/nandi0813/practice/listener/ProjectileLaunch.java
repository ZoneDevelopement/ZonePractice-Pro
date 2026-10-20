package dev.nandi0813.practice.listener;

import dev.nandi0813.practice.manager.fight.ffa.FFAManager;
import dev.nandi0813.practice.manager.fight.ffa.game.FFA;
import dev.nandi0813.practice.manager.fight.match.Match;
import dev.nandi0813.practice.manager.fight.match.MatchManager;
import dev.nandi0813.practice.manager.fight.util.BlockUtil;
import dev.nandi0813.practice.manager.server.ServerManager;
import dev.nandi0813.practice.util.PermanentConfig;
import org.bukkit.Location;
import org.bukkit.entity.Arrow;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.ProjectileHitEvent;

public class ProjectileLaunch implements Listener {

    @EventHandler
    public void onProjHit(ProjectileHitEvent e) {
        if (!(e.getEntity() instanceof Arrow arrow)) return;

        if (BlockUtil.hasMetadata(arrow, PermanentConfig.FIGHT_ENTITY)) {
            return;
        }

        // Fallback: if launch tagging was missed, recover ownership from shooter context.
        if (arrow.getShooter() instanceof Player shooter) {
            Match match = MatchManager.getInstance().getLiveMatchByPlayer(shooter);
            if (match != null) {
                BlockUtil.setMetadata(arrow, PermanentConfig.FIGHT_ENTITY, match);
                return;
            }

            FFA ffa = FFAManager.getInstance().getFFAByPlayer(shooter);
            if (ffa != null) {
                BlockUtil.setMetadata(arrow, PermanentConfig.FIGHT_ENTITY, ffa);
                return;
            }
        }

        // Arrows outside fights only get cleaned up in the lobby world; other worlds keep vanilla behaviour.
        Location lobby = ServerManager.getLobby();
        if (lobby != null && arrow.getWorld().equals(lobby.getWorld())) {
            arrow.remove();
        }
    }
}
