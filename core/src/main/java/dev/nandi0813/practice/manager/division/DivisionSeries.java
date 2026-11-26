package dev.nandi0813.practice.manager.division;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class DivisionSeries {

    public enum Type {
        PROMOTION,
        DEFENSE
    }

    private final Type type;
    // Config name of the division the series is for
    private final String division;

    private int wins;
    private int losses;

    public DivisionSeries(Type type, String division) {
        this.type = type;
        this.division = division;
    }
}
