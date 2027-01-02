package dev.nandi0813.practice.manager.fight.event.interfaces;

import dev.nandi0813.practice.manager.fight.event.enums.EventType;
import dev.nandi0813.practice.util.KitData;
import java.io.IOException;
import lombok.Getter;

/** Data of an event where every player gets the same kit. */
@Getter
public abstract class KitEventData extends EventData {

    private final KitData kitData = new KitData();

    protected KitEventData(EventType type) {
        super(type);
    }

    @Override
    protected void setCustomData() {
        kitData.saveData(config, "kit");
    }

    @Override
    protected void getCustomData() {
        kitData.getData(config, "kit");
    }

    @Override
    protected void enable() throws IOException {
        if (!kitData.isSet()) {
            throw new IOException("Kit data is not set.");
        }
    }
}
