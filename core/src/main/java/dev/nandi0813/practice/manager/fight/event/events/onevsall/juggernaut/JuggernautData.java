package dev.nandi0813.practice.manager.fight.event.events.onevsall.juggernaut;

import dev.nandi0813.practice.manager.fight.event.enums.EventType;
import dev.nandi0813.practice.manager.fight.event.interfaces.EventData;
import dev.nandi0813.practice.util.KitData;
import java.io.IOException;
import lombok.Getter;
import lombok.Setter;

@Getter
public class JuggernautData extends EventData {

    private final KitData juggernautKitData = new KitData();
    private final KitData playerKitData = new KitData();

    @Setter
    private boolean build = false;

    public JuggernautData() {
        super(EventType.JUGGERNAUT);
    }

    @Override
    protected void setCustomData() {
        config.set("build", build);

        if (juggernautKitData != null) {
            juggernautKitData.saveData(this.config, "juggernaut-kit");
        }

        playerKitData.saveData(this.config, "player-kit");
    }

    @Override
    protected void getCustomData() {
        build = config.getBoolean("build", false);

        if (juggernautKitData != null) {
            juggernautKitData.getData(this.config, "juggernaut-kit");
        }

        if (playerKitData != null) {
            playerKitData.getData(this.config, "player-kit");
        }
    }

    @Override
    protected void enable() throws IOException {
        if (juggernautKitData == null || !juggernautKitData.isSet()) {
            throw new IOException("Juggernaut kit data is not set.");
        }

        if (playerKitData == null || !playerKitData.isSet()) {
            throw new IOException("Player kit data is not set.");
        }
    }
}
