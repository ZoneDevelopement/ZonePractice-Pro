package dev.nandi0813.practice.manager.ladder.type;

import dev.nandi0813.practice.manager.ladder.abstraction.normal.NormalLadder;
import dev.nandi0813.practice.manager.ladder.enums.LadderType;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class Creeper extends NormalLadder {

    private double creeperExplosionDelay = 2.0;

    public Creeper(String name, LadderType type) {
        super(name, type);
    }

    public int getCreeperExplosionDelayTicks() {
        return (int) Math.round(creeperExplosionDelay * 20);
    }
}
