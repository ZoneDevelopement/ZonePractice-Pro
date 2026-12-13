package dev.nandi0813.practice.manager.arena.arenas;

import dev.nandi0813.practice.manager.arena.ArenaManager;
import dev.nandi0813.practice.manager.arena.ArenaType;
import dev.nandi0813.practice.manager.arena.arenas.interfaces.DisplayArena;
import dev.nandi0813.practice.manager.arena.arenas.interfaces.NormalArena;
import dev.nandi0813.practice.manager.arena.environment.ArenaTime;
import dev.nandi0813.practice.manager.arena.environment.ArenaWeather;
import dev.nandi0813.practice.manager.arena.gate.Gate;
import dev.nandi0813.practice.manager.arena.gate.GateAnimation;
import dev.nandi0813.practice.manager.arena.util.ArenaPicker;
import dev.nandi0813.practice.manager.arena.util.ArenaUtil;
import dev.nandi0813.practice.manager.gui.GUIManager;
import dev.nandi0813.practice.manager.gui.GUIType;
import dev.nandi0813.practice.manager.gui.setup.arena.ArenaGUISetupManager;
import dev.nandi0813.practice.manager.ladder.LadderManager;
import dev.nandi0813.practice.manager.ladder.abstraction.Ladder;
import dev.nandi0813.practice.manager.ladder.abstraction.normal.NormalLadder;
import dev.nandi0813.practice.manager.ladder.enums.LadderType;
import dev.nandi0813.practice.util.Common;
import java.util.*;
import lombok.Getter;
import lombok.Setter;
import org.bukkit.configuration.file.YamlConfiguration;

@Getter
public class Arena extends DisplayArena {

    private final List<ArenaCopy> copies = new ArrayList<>();

    @Setter
    private boolean copying = false;

    @Setter
    private Set<LadderType> assignedLadderTypes = new HashSet<>();

    @Setter
    private boolean allowCustomKitOnMap = true;

    @Setter
    private boolean frozen; // If the arena is frozen players can't start a new game with it.

    @Setter
    private int sideBuildLimit = 0;

    private final List<Gate> gates = new ArrayList<>();

    @Setter
    private GateAnimation gateAnimation; // null = ARENA.GATES.DEFAULT-ANIMATION

    @Setter
    private boolean staticBorder = false;

    public Arena(String name, ArenaType type) {
        super(name, type);

        this.build = type.isBuild();
        this.available = true;
        this.createCuboid();

        if (build) {
            loadCopies();
        }

        this.getData();
    }

    @Override
    public GateAnimation getGateAnimation() {
        return gateAnimation != null ? gateAnimation : GateAnimation.getDefault();
    }

    @Override
    public boolean isStaticBorder() {
        return staticBorder;
    }

    @Override
    public void setData() {
        YamlConfiguration config = arenaFile.getConfig();

        config.set("copies", null);
        for (ArenaCopy arenaCopy : copies) {
            arenaCopy.setBasicData(config, "copies." + arenaCopy.getName() + ".");
            config.set("copies." + arenaCopy.getName() + ".basic", arenaCopy.isBasic() ? true : null);
        }

        config.set("name", this.name);
        config.set("type", this.type.toString());
        config.set("enabled", this.enabled);
        config.set("ladderTypes", ArenaUtil.getLadderTypeNames(this));
        config.set("ladders", ArenaUtil.getLadderNames(this));
        config.set("allowCustomKitOnMap", this.allowCustomKitOnMap);

        if (this.getIcon() != null) config.set("icon", this.getIcon());

        config.set("sideBuildLimit", this.getSideBuildLimit());

        config.set("gates", null);
        for (int i = 0; i < gates.size(); i++) gates.get(i).save(config, "gates." + i + ".");
        config.set("gate-animation", gateAnimation != null ? gateAnimation.name() : null);
        config.set("static-border", this.staticBorder);
        config.set("time", this.arenaTime.name());
        config.set("weather", this.arenaWeather.name());
        config.set("locator-bar", this.locatorBar);

        super.setBasicData(config, "");

        arenaFile.saveFile();
    }

    @Override
    public void getData() {
        YamlConfiguration config = arenaFile.getConfig();

        if (config.isItemStack("icon")) this.setIcon(config.getItemStack("icon"));

        if (config.isInt("sideBuildLimit")) {
            this.setSideBuildLimit(config.getInt("sideBuildLimit"));

            if (this.getSideBuildLimit() < 0 || this.getSideBuildLimit() > 10) this.setSideBuildLimit(0);
        }

        if (config.isList("ladderTypes")) {
            for (String ladderTypeName : config.getStringList("ladderTypes")) {
                assignedLadderTypes.add(LadderType.valueOf(ladderTypeName));
            }
        }

        if (config.isList("ladders")) {
            for (String ladderName : config.getStringList("ladders")) {
                NormalLadder ladder = LadderManager.getInstance().getLadder(ladderName);

                if (ladder != null
                        && ladder.isEnabled()
                        && this.getAssignedLadderTypes().contains(ladder.getType())) assignedLadders.add(ladder);
            }
        }

        if (config.isBoolean("allowCustomKitOnMap")) {
            this.setAllowCustomKitOnMap(config.getBoolean("allowCustomKitOnMap"));
        }

        if (config.isConfigurationSection("gates")) {
            for (String key : Objects.requireNonNull(config.getConfigurationSection("gates"))
                    .getKeys(false)) {
                Gate gate = Gate.load(config, "gates." + key + ".");
                if (gate != null) gates.add(gate);
                else Common.sendConsoleMMMessage("<red>Invalid gate " + key + " in arena " + name + ", skipping it.");
            }
        }

        if (config.isString("gate-animation"))
            gateAnimation = GateAnimation.parse(config.getString("gate-animation"), null);

        if (config.isBoolean("static-border")) this.staticBorder = config.getBoolean("static-border");

        this.arenaTime = ArenaTime.parse(config.getString("time"), ArenaTime.DEFAULT);
        this.arenaWeather = ArenaWeather.parse(config.getString("weather"), ArenaWeather.DEFAULT);
        this.locatorBar = config.getBoolean("locator-bar", false);

        super.getBasicData(config, "");

        if (config.isBoolean("enabled")) this.setEnabled(config.getBoolean("enabled"));

        if (this.isEnabled() && !this.isReadyToEnable()) this.setEnabled(false);
        if (this.isDataLocked() && this.isEnabled()) this.setEnabled(false);
    }

    private void loadCopies() {
        if (!arenaFile.getConfig().isConfigurationSection("copies")) {
            return;
        }

        for (String copyName : Objects.requireNonNull(arenaFile.getConfig().getConfigurationSection("copies"))
                .getKeys(false)) {
            ArenaCopy arenaCopy = new ArenaCopy(copyName, this);
            arenaCopy.getBasicData(arenaFile.getConfig(), "copies." + copyName + ".");
            arenaCopy.setBasic(arenaFile.getConfig().getBoolean("copies." + copyName + ".basic", false));
            copies.add(arenaCopy);
        }
    }

    public void deleteLastCopy(boolean updateGUIs) {
        if (!build) return;
        if (copies.isEmpty()) return;

        ArenaCopy arenaCopy = copies.getLast();
        arenaCopy.delete();
        copies.remove(arenaCopy);
        ArenaManager.getInstance().getArenaCuboids().remove(cuboid);

        if (updateGUIs) {
            ArenaGUISetupManager.update(this, GUIType.Arena_Copy);
            ArenaGUISetupManager.update(this, GUIType.Arena_Main);
            GUIManager.getInstance().searchGUI(GUIType.Arena_Summary).update();
        }
    }

    public void deleteCopies() {
        if (!build) return;

        for (int i = 0; i < copies.size(); i++) deleteLastCopy(i == copies.size() - 1);

        arenaFile.saveFile();
    }

    @Override
    public boolean deleteData() {
        deleteCopies();

        ArenaManager.getInstance().getArenaCuboids().remove(cuboid);
        return arenaFile.getFile().delete();
    }

    /** Same as {@link #getAvailableArena(Ladder)} for a build ladder: the arena itself or a build-mode copy. */
    public NormalArena getAvailableArena() {
        return getAvailableArena(null);
    }

    public NormalArena getAvailableArena(Ladder ladder) {
        if (!enabled || frozen) return null;
        // Basic ladders on a build arena play only on its basic-mode copies.
        boolean basicCopies = build && ladder != null && !ladder.isBuild();
        if (!basicCopies && available && !ArenaManager.getInstance().isBotLeased(this)) return this;

        if (build) {
            // A copy that is still loaded from its last match starts faster.
            for (ArenaCopy arenaCopy : copies) {
                if (arenaCopy.isAvailable()
                        && arenaCopy.isBasic() == basicCopies
                        && !ArenaManager.getInstance().isBotLeased(arenaCopy)
                        && ArenaPicker.spawnsLoaded(arenaCopy)) {
                    return arenaCopy;
                }
            }

            for (ArenaCopy arenaCopy : copies) {
                if (arenaCopy.isAvailable()
                        && arenaCopy.isBasic() == basicCopies
                        && !ArenaManager.getInstance().isBotLeased(arenaCopy)) {
                    return arenaCopy;
                }
            }
        }

        return null;
    }

    public boolean hasCopies() {
        return build && !copies.isEmpty();
    }

    @Override
    public boolean isReadyToEnable() {
        if (this.getIcon() != null
                && cuboid != null
                && position1 != null
                && position2 != null
                && !assignedLadderTypes.isEmpty()) {
            if (assignedLadderTypes.contains(LadderType.BEDWARS)
                    || assignedLadderTypes.contains(LadderType.FIREBALL_FIGHT)
                    || assignedLadderTypes.contains(LadderType.MLG_RUSH)) return bedLoc1 != null && bedLoc2 != null;
            if (assignedLadderTypes.contains(LadderType.BRIDGES)
                    || assignedLadderTypes.contains(LadderType.BATTLE_RUSH))
                return portalLoc1 != null && portalLoc2 != null;
            return true;
        } else return false;
    }

    @Override
    public Set<NormalLadder> getAssignableLadders() {
        Set<NormalLadder> list = new HashSet<>();

        for (NormalLadder ladder : LadderManager.getInstance().getLadders()) {
            if (this.build || !ladder.isBuild()) {
                list.add(ladder);
            }
        }

        return list;
    }
}
