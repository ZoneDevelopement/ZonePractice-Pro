package dev.nandi0813.practice.manager.gui.setup.event;

import dev.nandi0813.practice.manager.fight.event.EventManager;
import dev.nandi0813.practice.manager.fight.event.interfaces.EventData;
import dev.nandi0813.practice.manager.gui.GUI;
import dev.nandi0813.practice.manager.gui.GUIManager;
import dev.nandi0813.practice.manager.gui.GUIType;
import dev.nandi0813.practice.manager.gui.setup.event.eventsettings.EventMainGui;
import dev.nandi0813.practice.manager.gui.setup.event.eventsettings.SettingsGui;
import java.util.HashMap;
import java.util.Map;
import lombok.Getter;

public class EventSetupManager {

    private static EventSetupManager instance;

    public static EventSetupManager getInstance() {
        if (instance == null) instance = new EventSetupManager();
        return instance;
    }

    @Getter
    private final Map<EventData, Map<GUIType, GUI>> eventSetupGUIs = new HashMap<>();

    public void buildEventSetupGUIs(EventData eventData) {
        Map<GUIType, GUI> guis = new HashMap<>();

        guis.put(GUIType.Event_Main, new EventMainGui(eventData));
        guis.put(GUIType.Event_Settings, new SettingsGui(eventData));

        eventSetupGUIs.put(eventData, guis);
    }

    public void loadGUIs() {
        GUIManager.getInstance().addGUI(new EventSummaryGui());

        for (EventData eventData : EventManager.getInstance().getEventData().values()) buildEventSetupGUIs(eventData);
    }
}
