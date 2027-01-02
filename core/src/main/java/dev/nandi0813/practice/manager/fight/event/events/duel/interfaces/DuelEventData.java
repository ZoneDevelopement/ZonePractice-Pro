package dev.nandi0813.practice.manager.fight.event.events.duel.interfaces;

import dev.nandi0813.practice.manager.fight.event.enums.EventType;
import dev.nandi0813.practice.manager.fight.event.interfaces.KitEventData;
import java.io.IOException;
import org.bukkit.Location;

public abstract class DuelEventData extends KitEventData {

    public DuelEventData(EventType type) {
        super(type);
    }

    public Location getLocation1() {
        return spawns.get(0);
    }

    public Location getLocation2() {
        return spawns.get(1);
    }

    @Override
    protected void enable() throws IOException {
        super.enable();

        if (spawns.size() != 2) {
            throw new IOException("Spawn positions are not set. Or not equal to 2. Current size: " + spawns.size());
        }
    }
}
