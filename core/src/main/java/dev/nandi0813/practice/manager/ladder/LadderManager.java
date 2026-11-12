package dev.nandi0813.practice.manager.ladder;

import dev.nandi0813.practice.ZonePractice;
import dev.nandi0813.practice.manager.arena.ArenaManager;
import dev.nandi0813.practice.manager.arena.arenas.interfaces.DisplayArena;
import dev.nandi0813.practice.manager.backend.ConfigManager;
import dev.nandi0813.practice.manager.gui.GUIManager;
import dev.nandi0813.practice.manager.gui.guis.customladder.EditorMenuGui;
import dev.nandi0813.practice.manager.gui.guis.customladder.premadecustom.CustomLadderSelectorGui;
import dev.nandi0813.practice.manager.gui.guis.queue.CustomKit.ChooseQueueTypeGui;
import dev.nandi0813.practice.manager.gui.guis.queue.WeightClassQueueGui;
import dev.nandi0813.practice.manager.gui.setup.ladder.LadderSetupManager;
import dev.nandi0813.practice.manager.ladder.abstraction.Ladder;
import dev.nandi0813.practice.manager.ladder.abstraction.normal.NormalLadder;
import dev.nandi0813.practice.manager.ladder.enums.LadderType;
import dev.nandi0813.practice.util.Common;
import dev.nandi0813.practice.util.StartUpCallback;
import java.io.File;
import java.io.IOException;
import java.lang.reflect.InvocationTargetException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.CopyOnWriteArrayList;
import lombok.Getter;
import org.bukkit.Bukkit;
import org.bukkit.configuration.file.YamlConfiguration;

public class LadderManager {

    private static LadderManager instance;

    public static LadderManager getInstance() {
        if (instance == null) instance = new LadderManager();
        return instance;
    }

    private LadderManager() {}

    @Getter
    private final List<NormalLadder> ladders = new CopyOnWriteArrayList<>();

    private final File folder = new File(ZonePractice.getInstance().getDataFolder() + "/ladders");

    @Getter
    private static final int DEFAULT_ELO = ConfigManager.getInt("QUEUE.RANKED.DEFAULT-ELO");

    public NormalLadder getLadder(String ladderName) {
        for (NormalLadder ladder : ladders) if (ladder.getName().equalsIgnoreCase(ladderName)) return ladder;
        return null;
    }

    public List<NormalLadder> getEnabledLadders() {
        List<NormalLadder> list = new ArrayList<>();
        for (NormalLadder ladder : ladders) if (ladder.isEnabled()) list.add(ladder);
        return list;
    }

    /** Copies the source ladder's file under a new name and loads it as a new, disabled ladder. */
    public NormalLadder cloneLadder(NormalLadder source, String name) throws IOException, ReflectiveOperationException {
        source.setData();
        YamlConfiguration config =
                YamlConfiguration.loadConfiguration(source.getLadderFile().getFile());
        config.set("name", name);
        config.set("enabled", false);
        config.save(new File(folder, name.toLowerCase() + ".yml"));

        NormalLadder clone = (NormalLadder) source.getType()
                .getClassInstance()
                .getConstructor(String.class, LadderType.class)
                .newInstance(name, source.getType());

        // Restored by LadderUtil.enableLadder once the clone is enabled.
        clone.getPreviouslyAssignedArenas().addAll(source.getPreviouslyAssignedArenas());
        for (DisplayArena arena : ArenaManager.getInstance().getArenaList())
            if (arena.getAssignedLadders().contains(source))
                clone.getPreviouslyAssignedArenas().add(arena.getName());

        ladders.add(clone);
        ladders.sort(Comparator.comparing(Ladder::getName));
        return clone;
    }

    public void loadLadders(final StartUpCallback startUpCallback) {
        Bukkit.getScheduler().runTaskAsynchronously(ZonePractice.getInstance(), () -> {
            if (folder.isDirectory() && folder.listFiles() != null) {
                for (File ladderFile : Objects.requireNonNull(folder.listFiles())) {
                    if (ladderFile.isFile() && ladderFile.getName().endsWith(".yml")) {
                        YamlConfiguration config = YamlConfiguration.loadConfiguration(ladderFile);

                        if (config.isString("type")) {
                            String name = config.getString("name");

                            try {
                                LadderType type = LadderType.valueOf(config.getString("type"));

                                ladders.add((NormalLadder) type.getClassInstance()
                                        .getConstructor(String.class, LadderType.class)
                                        .newInstance(name, type));
                            } catch (IllegalArgumentException e) {
                                Common.sendConsoleMMMessage("<red>Invalid ladder format for ladder " + name + ".");
                            } catch (NoSuchMethodException
                                    | InvocationTargetException
                                    | InstantiationException
                                    | IllegalAccessException e) {
                                throw new RuntimeException(e);
                            }
                        }
                    }
                }
            }

            Bukkit.getScheduler().runTask(ZonePractice.getInstance(), startUpCallback::onLoadingDone);
        });
    }

    public void loadGUIs() {
        LadderSetupManager.getInstance().loadGUIs();
        GUIManager.getInstance().addGUI(new WeightClassQueueGui(false));
        GUIManager.getInstance().addGUI(new WeightClassQueueGui(true));
        GUIManager.getInstance().addGUI(new ChooseQueueTypeGui());
        GUIManager.getInstance().addGUI(new CustomLadderSelectorGui());
        GUIManager.getInstance().addGUI(new EditorMenuGui());
    }

    public void saveLadders() {
        for (NormalLadder ladder : ladders) ladder.setData();
    }
}
