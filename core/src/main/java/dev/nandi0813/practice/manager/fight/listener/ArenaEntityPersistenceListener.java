package dev.nandi0813.practice.manager.fight.listener;

import com.destroystokyo.paper.event.entity.EntityAddToWorldEvent;
import dev.nandi0813.practice.manager.fight.util.FightUtil;
import dev.nandi0813.practice.manager.leaderboard.hologram.TextDisplayFactory;
import dev.nandi0813.practice.util.interfaces.Spectatable;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;

public class ArenaEntityPersistenceListener implements Listener {

    // Non-persistent entities are discarded on chunk unload, so nothing spawned during a fight is saved into the arena.
    @EventHandler
    public void onAdd(EntityAddToWorldEvent event) {
        Entity entity = event.getEntity();
        if (entity instanceof Player || TextDisplayFactory.isHologramTextDisplay(entity)) return;

        for (Spectatable spectatable : FightUtil.getSpectatables()) {
            if (spectatable.getCuboid() != null && spectatable.getCuboid().contains(entity.getLocation())) {
                entity.setPersistent(false);
                return;
            }
        }
    }
}
