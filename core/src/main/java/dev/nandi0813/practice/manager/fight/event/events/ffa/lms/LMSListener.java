package dev.nandi0813.practice.manager.fight.event.events.ffa.lms;

import dev.nandi0813.practice.manager.fight.event.enums.EventStatus;
import dev.nandi0813.practice.manager.fight.event.events.ffa.interfaces.FFAListener;
import dev.nandi0813.practice.manager.fight.event.interfaces.Event;
import java.util.Objects;
import org.bukkit.attribute.Attribute;
import org.bukkit.entity.Player;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.player.PlayerMoveEvent;

public class LMSListener extends FFAListener {

    @Override
    public void onEntityDamage(Event event, EntityDamageEvent e) {
        if (event instanceof LMS) {
            Player player = (Player) e.getEntity();

            if (!event.getStatus().equals(EventStatus.LIVE)) {
                e.setCancelled(true);
                return;
            }

            if (e.getCause().equals(EntityDamageEvent.DamageCause.VOID)) {
                event.killPlayer(player, true);
                return;
            }

            if (player.getHealth() - e.getFinalDamage() <= 0) {
                e.setDamage(0);
                player.setHealth(Objects.requireNonNull(player.getAttribute(Attribute.MAX_HEALTH))
                        .getValue());
                event.killPlayer(player, false);
            }
        }
    }

    @Override
    public void onPlayerMove(Event event, PlayerMoveEvent e) {
        if (event instanceof LMS lms) {
            if (event.getStatus().equals(EventStatus.LIVE)) {
                Player player = e.getPlayer();

                if (!lms.getEventData().getCuboid().contains(player.getLocation())) {
                    lms.killPlayer(player, true);
                }
            }
        }
    }
}
