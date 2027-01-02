package dev.nandi0813.practice.util;

import dev.nandi0813.practice.ZonePractice;

public final class StartUpUtil {

    private StartUpUtil() {}

    public static void loadStartUpProgressMap() {
        for (StartUpTypes startUpType : StartUpTypes.values())
            ZonePractice.getInstance().getStartUpProgress().put(startUpType, false);
    }
}
