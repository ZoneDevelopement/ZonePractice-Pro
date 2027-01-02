package dev.nandi0813.practice.manager.gui.setup.arena;

import dev.nandi0813.practice.ZonePractice;
import dev.nandi0813.practice.manager.arena.ArenaManager;
import dev.nandi0813.practice.manager.arena.arenas.Arena;
import dev.nandi0813.practice.manager.arena.arenas.FFAArena;
import dev.nandi0813.practice.manager.arena.arenas.interfaces.DisplayArena;
import dev.nandi0813.practice.manager.gui.GUI;
import dev.nandi0813.practice.manager.gui.GUIManager;
import dev.nandi0813.practice.manager.gui.GUIType;
import dev.nandi0813.practice.manager.gui.setup.arena.arenasettings.normal.ArenaMainGui;
import dev.nandi0813.practice.manager.gui.setup.arena.arenasettings.normal.ArenaSettingsGui;
import dev.nandi0813.practice.manager.gui.setup.arena.arenasettings.normal.CopyGui;
import dev.nandi0813.practice.manager.gui.setup.arena.arenasettings.normal.LadderSingleGui;
import dev.nandi0813.practice.manager.gui.setup.arena.arenasettings.normal.LadderTypeGui;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import lombok.Getter;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

@Getter
public class ArenaGUISetupManager {

    private static ArenaGUISetupManager instance;

    public static ArenaGUISetupManager getInstance() {
        if (instance == null) instance = new ArenaGUISetupManager();
        return instance;
    }

    public static GUI getGUI(DisplayArena arena, GUIType type) {
        Map<GUIType, GUI> guis = getInstance().arenaSetupGUIs.get(arena);
        return guis == null ? null : guis.get(type);
    }

    public static void open(DisplayArena arena, GUIType type, Player player) {
        GUI gui = getGUI(arena, type);
        if (gui != null) gui.open(player);
    }

    public static void update(DisplayArena arena, GUIType type) {
        GUI gui = getGUI(arena, type);
        if (gui != null) gui.update();
    }

    private final Map<DisplayArena, Map<GUIType, GUI>> arenaSetupGUIs = new HashMap<>();

    public void buildArenaSetupGUIs(DisplayArena arena) {
        Map<GUIType, GUI> guis = new HashMap<>();

        if (arena instanceof FFAArena) {
            guis.put(
                    GUIType.Arena_Main,
                    new dev.nandi0813.practice.manager.gui.setup.arena.arenasettings.ffa.ArenaMainGui(
                            (FFAArena) arena));
            guis.put(
                    GUIType.Arena_Ladders_Single,
                    new dev.nandi0813.practice.manager.gui.setup.arena.arenasettings.ffa.LadderSingleGui(
                            (FFAArena) arena));
        } else {
            guis.put(GUIType.Arena_Main, new ArenaMainGui((Arena) arena));
            guis.put(GUIType.Arena_Settings, new ArenaSettingsGui((Arena) arena));
            guis.put(GUIType.Arena_Ladders_Single, new LadderSingleGui((Arena) arena));
            guis.put(GUIType.Arena_Ladders_Type, new LadderTypeGui((Arena) arena));
            if (arena.isBuild()) guis.put(GUIType.Arena_Copy, new CopyGui((Arena) arena));
        }

        arenaSetupGUIs.put(arena, guis);
    }

    public void loadGUIs() {
        Bukkit.getScheduler().runTaskAsynchronously(ZonePractice.getInstance(), () -> {
            GUIManager.getInstance().addGUI(new ArenaSummaryGui());

            for (DisplayArena arena : new ArrayList<>(ArenaManager.getInstance().getArenaList())) {
                buildArenaSetupGUIs(arena);
            }
        });
    }

    public void removeArenaGUIs(DisplayArena arena) {
        for (GUI gui : arenaSetupGUIs.get(arena).values()) {
            for (Player player : new ArrayList<>(gui.getInGuiPlayers().keySet())) {
                GUIManager.getInstance().searchGUI(GUIType.Arena_Summary).open(player);
            }
        }

        arenaSetupGUIs.remove(arena);
        GUIManager.getInstance().searchGUI(GUIType.Arena_Summary).update();
    }
}
