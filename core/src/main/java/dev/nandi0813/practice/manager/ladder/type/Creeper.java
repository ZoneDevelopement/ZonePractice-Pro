package dev.nandi0813.practice.manager.ladder.type;

import dev.nandi0813.practice.manager.ladder.abstraction.normal.NormalLadder;
import dev.nandi0813.practice.manager.ladder.enums.LadderType;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class Creeper extends NormalLadder {

    // No initializer: it would run after NormalLadder's constructor loads the value. LadderFile defaults it to 2.0.
    private double creeperExplosionDelay;

    public Creeper(String name, LadderType type) {
        super(name, type);
    }

    public int getCreeperExplosionDelayTicks() {
        return (int) Math.round(creeperExplosionDelay * 20);
    }
}
