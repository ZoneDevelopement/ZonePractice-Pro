package dev.nandi0813.practice.manager.profile.rivalry;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@NoArgsConstructor
@AllArgsConstructor
public class RivalryRecord {

    private int wins;
    private int losses;

    public void addWin() {
        wins++;
    }

    public void addLoss() {
        losses++;
    }
}
