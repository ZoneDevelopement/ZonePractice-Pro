package dev.nandi0813.practice.manager.gui.setup.event;

import dev.nandi0813.practice.manager.backend.GUIFile;
import dev.nandi0813.practice.manager.fight.event.interfaces.EventData;
import org.bukkit.inventory.ItemStack;

public enum EventSetupUtil {
    ;

    public static ItemStack getBroadcastIntervalItem(final int broadcastInterval) {
        return GUIFile.getGuiItem("GUIS.SETUP.EVENT.EVENT-SETTINGS.ICONS.BROADCAST-INTERVAL")
                .replace("%broadcastInterval%", String.valueOf(broadcastInterval))
                .get();
    }

    public static ItemStack getWaitBeforeStartItem(final int waitBeforeStart) {
        return GUIFile.getGuiItem("GUIS.SETUP.EVENT.EVENT-SETTINGS.ICONS.WAIT-BEFORE-START")
                .replace("%waitBeforeStart%", String.valueOf(waitBeforeStart))
                .get();
    }

    public static ItemStack getMaxQueueTimeItem(int queueTime) {
        return GUIFile.getGuiItem("GUIS.SETUP.EVENT.EVENT-SETTINGS.ICONS.MAX-QUEUE-TIME")
                .replace("%queueTime%", String.valueOf(queueTime / 60))
                .get();
    }

    public static ItemStack getDurationItem(EventData eventData) {
        return switch (eventData.getType()) {
            case TNTTAG ->
                GUIFile.getGuiItem("GUIS.SETUP.EVENT.EVENT-SETTINGS.ICONS.DURATION.TNTTAG")
                        .replace("%explodeTime%", String.valueOf(eventData.getDuration()))
                        .get();
            case BRACKETS, SUMO ->
                GUIFile.getGuiItem("GUIS.SETUP.EVENT.EVENT-SETTINGS.ICONS.DURATION.SUMO&BRACKETS")
                        .replace("%roundDuration%", String.valueOf(eventData.getDuration() / 60))
                        .get();
            default ->
                GUIFile.getGuiItem("GUIS.SETUP.EVENT.EVENT-SETTINGS.ICONS.DURATION.OTHER")
                        .replace("%duration%", String.valueOf(eventData.getDuration() / 60))
                        .get();
        };
    }

    public static ItemStack getStartTimeItem(int startTime) {
        return GUIFile.getGuiItem("GUIS.SETUP.EVENT.EVENT-SETTINGS.ICONS.START-TIME")
                .replace("%startTime%", String.valueOf(startTime))
                .get();
    }

    public static ItemStack getMinPlayerItem(int minPlayer) {
        return GUIFile.getGuiItem("GUIS.SETUP.EVENT.EVENT-SETTINGS.ICONS.MIN-PLAYER")
                .replace("%minPlayer%", String.valueOf(minPlayer))
                .get();
    }

    public static ItemStack getMaxPlayerItem(int maxPlayer) {
        return GUIFile.getGuiItem("GUIS.SETUP.EVENT.EVENT-SETTINGS.ICONS.MAX-PLAYER")
                .replace("%maxPlayer%", String.valueOf(maxPlayer))
                .get();
    }

    public static ItemStack getBuildItem(boolean build) {
        return GUIFile.getGuiItem("GUIS.SETUP.EVENT.EVENT-SETTINGS.ICONS.BUILD." + (build ? "ENABLED" : "DISABLED"))
                .get();
    }
}
