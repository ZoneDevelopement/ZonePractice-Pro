package dev.nandi0813.practice.manager.gui.setup.event.eventsettings;

import dev.nandi0813.practice.ZonePractice;
import dev.nandi0813.practice.manager.backend.GUIFile;
import dev.nandi0813.practice.manager.fight.event.events.onevsall.juggernaut.JuggernautData;
import dev.nandi0813.practice.manager.fight.event.interfaces.EventData;
import dev.nandi0813.practice.manager.gui.GUI;
import dev.nandi0813.practice.manager.gui.GUIManager;
import dev.nandi0813.practice.manager.gui.GUIType;
import dev.nandi0813.practice.manager.gui.setup.event.EventSetupManager;
import dev.nandi0813.practice.util.Common;
import dev.nandi0813.practice.util.InventoryUtil;
import java.util.function.IntConsumer;
import lombok.Getter;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

@Getter
public class SettingsGui extends GUI {

    private static final String ICONS = "GUIS.SETUP.EVENT.EVENT-SETTINGS.ICONS.";

    private final EventData eventData;

    public SettingsGui(EventData eventData) {
        super(GUIType.Event_Settings);
        this.gui.put(
                1,
                InventoryUtil.createInventory(
                        GUIFile.getString("GUIS.SETUP.EVENT.EVENT-SETTINGS.TITLE")
                                .replace("%eventName%", eventData.getType().getName()),
                        3));
        this.eventData = eventData;

        build();
    }

    @Override
    public void build() {
        // Frame
        for (int i = 0; i < gui.get(1).getSize(); i++) gui.get(1).setItem(i, GUIManager.getFILLER_ITEM());

        // Back to Ladder Gui Icon
        gui.get(1)
                .setItem(
                        18,
                        GUIFile.getGuiItem("GUIS.SETUP.EVENT.EVENT-SETTINGS.ICONS.BACK-TO")
                                .get());

        update();
    }

    @Override
    public void update() {
        Bukkit.getScheduler().runTaskAsynchronously(ZonePractice.getInstance(), () -> {
            setIcon(10, "BROADCAST-INTERVAL", "%broadcastInterval%", eventData.getBroadcastInterval());
            setIcon(11, "WAIT-BEFORE-START", "%waitBeforeStart%", eventData.getWaitBeforeStart());
            setIcon(12, "MAX-QUEUE-TIME", "%queueTime%", eventData.getMaxQueueTime() / 60);
            switch (eventData.getType()) {
                case TNTTAG -> setIcon(13, "DURATION.TNTTAG", "%explodeTime%", eventData.getDuration());
                case BRACKETS, SUMO ->
                    setIcon(13, "DURATION.SUMO&BRACKETS", "%roundDuration%", eventData.getDuration() / 60);
                default -> setIcon(13, "DURATION.OTHER", "%duration%", eventData.getDuration() / 60);
            }
            setIcon(14, "START-TIME", "%startTime%", eventData.getStartTime());
            setIcon(15, "MIN-PLAYER", "%minPlayer%", eventData.getMinPlayer());
            setIcon(16, "MAX-PLAYER", "%maxPlayer%", eventData.getMaxPlayer());
            if (eventData instanceof JuggernautData juggernautData)
                gui.get(1)
                        .setItem(
                                22,
                                GUIFile.getGuiItem(
                                                ICONS + "BUILD." + (juggernautData.isBuild() ? "ENABLED" : "DISABLED"))
                                        .get());

            updatePlayers();
        });
    }

    private void setIcon(int slot, String key, String placeholder, int value) {
        gui.get(1)
                .setItem(
                        slot,
                        GUIFile.getGuiItem(ICONS + key)
                                .replace(placeholder, String.valueOf(value))
                                .get());
    }

    @Override
    public void handleClickEvent(InventoryClickEvent e) {
        Player player = (Player) e.getWhoClicked();
        Inventory inventory = e.getView().getTopInventory();

        ItemStack item = e.getCurrentItem();
        ClickType click = e.getClick();
        int slot = e.getRawSlot();

        e.setCancelled(true);

        if (inventory.getSize() <= slot) return;
        if (item == null) return;
        if (item.equals(GUIManager.getFILLER_ITEM())) return;

        if (slot == 18) {
            EventSetupManager.getInstance()
                    .getEventSetupGUIs()
                    .get(eventData)
                    .get(GUIType.Event_Main)
                    .open(player);
            return;
        }

        if (eventData.isEnabled()) {
            Common.sendLang(player, "COMMAND.SETUP.EVENT.CANT-EDIT-ENABLED");
            return;
        }

        switch (slot) {
            case 10 -> step(click, eventData.getBroadcastInterval(), 5, 30, 1, eventData::setBroadcastInterval);
            case 11 -> step(click, eventData.getWaitBeforeStart(), 5, 60, 1, eventData::setWaitBeforeStart);
            case 12 -> step(click, eventData.getMaxQueueTime(), 5 * 30, 30 * 30, 60, eventData::setMaxQueueTime);
            case 13 -> {
                int duration = eventData.getDuration();
                switch (eventData.getType()) {
                    case TNTTAG -> step(click, duration, 10, 60, 1, eventData::setDuration);
                    case BRACKETS, SUMO -> step(click, duration, 2 * 60, 15 * 60, 60, eventData::setDuration);
                    default -> step(click, duration, 10 * 60, 75 * 60, 60, eventData::setDuration);
                }
            }
            case 14 -> step(click, eventData.getStartTime(), 0, 10, 1, eventData::setStartTime);
            case 15 -> step(click, eventData.getMinPlayer(), 2, eventData.getMaxPlayer(), 1, eventData::setMinPlayer);
            case 16 -> step(click, eventData.getMaxPlayer(), eventData.getMinPlayer(), 100, 1, eventData::setMaxPlayer);
            case 22 -> {
                if (eventData instanceof JuggernautData juggernautData)
                    juggernautData.setBuild(!juggernautData.isBuild());
            }
        }

        update();
    }

    /** Only the old value is checked against the limits, so a step may end past them. */
    private static void step(ClickType click, int value, int min, int max, int step, IntConsumer setter) {
        if (click.isLeftClick() && value > min) setter.accept(value - step);
        else if (click.isRightClick() && value < max) setter.accept(value + step);
    }
}
