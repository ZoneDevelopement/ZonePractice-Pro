package dev.nandi0813.practice.manager.arena.arenas;

import dev.nandi0813.practice.manager.arena.ArenaManager;
import dev.nandi0813.practice.manager.arena.ArenaType;
import dev.nandi0813.practice.manager.arena.arenas.interfaces.DisplayArena;
import dev.nandi0813.practice.manager.arena.environment.ArenaTime;
import dev.nandi0813.practice.manager.arena.environment.ArenaWeather;
import dev.nandi0813.practice.manager.arena.util.ArenaUtil;
import dev.nandi0813.practice.manager.backend.ConfigManager;
import dev.nandi0813.practice.manager.fight.ffa.game.FFA;
import dev.nandi0813.practice.manager.gui.GUI;
import dev.nandi0813.practice.manager.gui.GUIType;
import dev.nandi0813.practice.manager.gui.setup.arena.ArenaGUISetupManager;
import dev.nandi0813.practice.manager.ladder.LadderManager;
import dev.nandi0813.practice.manager.ladder.abstraction.normal.NormalLadder;
import dev.nandi0813.practice.manager.ladder.enums.LadderType;
import dev.nandi0813.practice.util.Cuboid;
import java.util.HashSet;
import java.util.Set;
import lombok.Getter;
import org.bukkit.Location;
import org.bukkit.block.Block;
import org.bukkit.configuration.file.YamlConfiguration;

@Getter
public class FFAArena extends DisplayArena {

    private static final boolean DEFAULT_HEALTH_RESET_ON_KILL = ConfigManager.getBoolean("FFA.HEALTH-RESET-ON-KILL");
    private static final boolean DEFAULT_HEALTH_BELOW_NAME = ConfigManager.getBoolean("FFA.HEALTH-BELOW-NAME");
    private static final boolean DEFAULT_ALLOW_DROP_ITEMS = ConfigManager.getBoolean("FFA.ALLOW-DROP-ITEMS");
    private static final boolean DEFAULT_ALLOW_PICKUP_ITEMS = ConfigManager.getBoolean("FFA.ALLOW-PICKUP-ITEMS");

    private final FFA ffa;
    private boolean reKitAfterKill;
    private boolean lobbyAfterDeath;
    private boolean healthResetOnKill;
    private boolean healthBelowName;
    private boolean mapBlowable;
    private boolean allowDropItems;
    private boolean allowPickupItems;
    private boolean protectArenaBlocks;
    private boolean staticBorder = false;
    private Location safeSpotCorner1;
    private Location safeSpotCorner2;
    private Cuboid safeSpotCuboid;

    public FFAArena(String name) {
        super(name, ArenaType.FFA);

        this.bedLoc1 = null;
        this.bedLoc2 = null;
        this.portalLoc1 = null;
        this.portalLoc2 = null;
        this.portalProtection = false;
        this.healthResetOnKill = DEFAULT_HEALTH_RESET_ON_KILL;
        this.healthBelowName = DEFAULT_HEALTH_BELOW_NAME;
        this.allowDropItems = DEFAULT_ALLOW_DROP_ITEMS;
        this.allowPickupItems = DEFAULT_ALLOW_PICKUP_ITEMS;

        this.getData();

        this.ffa = new FFA(this);
        this.ffa.open();
    }

    @Override
    public void setData() {
        YamlConfiguration config = arenaFile.getConfig();

        config.set("name", this.name);
        config.set("type", this.type.toString());
        config.set("enabled", this.enabled);

        if (this.getIcon() != null) config.set("icon", this.getIcon());

        config.set("build", this.build);
        config.set("reKitAfterKill", this.reKitAfterKill);
        config.set("lobbyAfterDeath", this.lobbyAfterDeath);
        config.set("healthResetOnKill", this.healthResetOnKill);
        config.set("healthBelowName", this.healthBelowName);
        config.set("mapBlowable", this.mapBlowable);
        config.set("allowDropItems", this.allowDropItems);
        config.set("allowPickupItems", this.allowPickupItems);
        config.set("protectArenaBlocks", this.protectArenaBlocks);
        config.set("static-border", this.staticBorder);
        config.set("safe-spot.corner1", this.safeSpotCorner1);
        config.set("safe-spot.corner2", this.safeSpotCorner2);
        config.set("time", this.arenaTime.name());
        config.set("weather", this.arenaWeather.name());
        config.set("locator-bar", this.locatorBar);

        config.set("ladders", ArenaUtil.getLadderNames(this));

        super.setBasicData(config, "");

        arenaFile.saveFile();
    }

    @Override
    public void getData() {
        YamlConfiguration config = arenaFile.getConfig();

        if (config.isItemStack("icon")) this.setIcon(config.getItemStack("icon"));

        if (config.isBoolean("build")) this.setBuild(config.getBoolean("build"));

        if (config.isBoolean("reKitAfterKill")) this.setReKitAfterKill(config.getBoolean("reKitAfterKill"));

        if (config.isBoolean("lobbyAfterDeath")) this.setLobbyAfterDeath(config.getBoolean("lobbyAfterDeath"));

        if (config.isBoolean("healthResetOnKill")) this.setHealthResetOnKill(config.getBoolean("healthResetOnKill"));

        if (config.isBoolean("healthBelowName")) this.setHealthBelowName(config.getBoolean("healthBelowName"));

        if (config.isBoolean("mapBlowable")) this.setMapBlowable(config.getBoolean("mapBlowable"));

        if (config.isBoolean("allowDropItems")) this.setAllowDropItems(config.getBoolean("allowDropItems"));

        if (config.isBoolean("allowPickupItems")) this.setAllowPickupItems(config.getBoolean("allowPickupItems"));

        if (config.isBoolean("protectArenaBlocks")) this.setProtectArenaBlocks(config.getBoolean("protectArenaBlocks"));

        if (config.isBoolean("static-border")) this.setStaticBorder(config.getBoolean("static-border"));

        if (config.isLocation("safe-spot.corner1")) this.safeSpotCorner1 = config.getLocation("safe-spot.corner1");
        if (config.isLocation("safe-spot.corner2")) this.safeSpotCorner2 = config.getLocation("safe-spot.corner2");
        this.createSafeSpotCuboid();

        this.arenaTime = ArenaTime.parse(config.getString("time"), ArenaTime.DEFAULT);
        this.arenaWeather = ArenaWeather.parse(config.getString("weather"), ArenaWeather.DEFAULT);
        this.locatorBar = config.getBoolean("locator-bar", false);

        if (config.isList("ladders")) {
            for (String ladderName : config.getStringList("ladders")) {
                NormalLadder ladder = LadderManager.getInstance().getLadder(ladderName);

                if (ladder != null && ladder.isEnabled()) assignedLadders.add(ladder);
            }
        }

        super.getBasicData(config, "");

        if (config.isBoolean("enabled")) this.setEnabled(config.getBoolean("enabled"));

        if (this.isEnabled() && !this.isReadyToEnable()) this.setEnabled(false);
        if (this.isDataLocked() && this.isEnabled()) this.setEnabled(false);
    }

    @Override
    public boolean isReadyToEnable() {
        return this.getIcon() != null && cuboid != null && !ffaPositions.isEmpty() && !assignedLadders.isEmpty();
    }

    @Override
    public Set<NormalLadder> getAssignableLadders() {
        Set<NormalLadder> list = new HashSet<>();

        for (NormalLadder ladder : LadderManager.getInstance().getLadders()) {
            if (this.build
                    && ladder.getType().equals(LadderType.BUILD)
                    && ladder.getLadderKnockback().isDefault()) list.add(ladder);
            else if (!this.build
                    && ladder.getType().equals(LadderType.BASIC)
                    && ladder.getLadderKnockback().isDefault()) list.add(ladder);
        }

        return list;
    }

    @Override
    public boolean deleteData() {
        ArenaManager.getInstance().getArenaCuboids().remove(cuboid);
        return arenaFile.getFile().delete();
    }

    public void setReKitAfterKill(boolean reKitAfterKill) throws IllegalStateException {
        if (this.enabled) {
            throw new IllegalStateException("Cannot edit while arena is enabled.");
        }

        this.reKitAfterKill = reKitAfterKill;
    }

    public void setLobbyAfterDeath(boolean lobbyAfterDeath) throws IllegalStateException {
        if (this.enabled) {
            throw new IllegalStateException("Cannot edit while arena is enabled.");
        }

        this.lobbyAfterDeath = lobbyAfterDeath;
    }

    public void setHealthResetOnKill(boolean healthResetOnKill) throws IllegalStateException {
        if (this.enabled) {
            throw new IllegalStateException("Cannot edit while arena is enabled.");
        }

        this.healthResetOnKill = healthResetOnKill;
    }

    public void setHealthBelowName(boolean healthBelowName) throws IllegalStateException {
        if (this.enabled) {
            throw new IllegalStateException("Cannot edit while arena is enabled.");
        }

        this.healthBelowName = healthBelowName;
    }

    public void setMapBlowable(boolean mapBlowable) {
        if (this.enabled) {
            throw new IllegalStateException("Cannot edit while arena is enabled.");
        }

        this.mapBlowable = mapBlowable;
    }

    public void setAllowDropItems(boolean allowDropItems) {
        if (this.enabled) {
            throw new IllegalStateException("Cannot edit while arena is enabled.");
        }

        this.allowDropItems = allowDropItems;
    }

    public void setAllowPickupItems(boolean allowPickupItems) throws IllegalStateException {
        if (this.enabled) {
            throw new IllegalStateException("Cannot edit while arena is enabled.");
        }

        this.allowPickupItems = allowPickupItems;
    }

    public void setProtectArenaBlocks(boolean protectArenaBlocks) throws IllegalStateException {
        if (this.enabled) {
            throw new IllegalStateException("Cannot edit while arena is enabled.");
        }

        this.protectArenaBlocks = protectArenaBlocks;
    }

    @Override
    public boolean isStaticBorder() {
        return this.staticBorder;
    }

    public void setStaticBorder(boolean staticBorder) throws IllegalStateException {
        if (this.enabled) {
            throw new IllegalStateException("Cannot edit while arena is enabled.");
        }

        this.staticBorder = staticBorder;
    }

    public void setSafeSpotCorner1(Location corner1) throws IllegalStateException {
        if (this.enabled) {
            throw new IllegalStateException("Cannot edit while arena is enabled.");
        }

        this.safeSpotCorner1 = corner1;
        this.createSafeSpotCuboid();
    }

    public void setSafeSpotCorner2(Location corner2) throws IllegalStateException {
        if (this.enabled) {
            throw new IllegalStateException("Cannot edit while arena is enabled.");
        }

        this.safeSpotCorner2 = corner2;
        this.createSafeSpotCuboid();
    }

    public void clearSafeSpot() throws IllegalStateException {
        if (this.enabled) {
            throw new IllegalStateException("Cannot edit while arena is enabled.");
        }

        this.safeSpotCorner1 = null;
        this.safeSpotCorner2 = null;
        this.safeSpotCuboid = null;
    }

    public void createSafeSpotCuboid() {
        if (this.safeSpotCorner1 != null
                && this.safeSpotCorner2 != null
                && this.safeSpotCorner1.getWorld() != null
                && this.safeSpotCorner1.getWorld().equals(this.safeSpotCorner2.getWorld())) {
            this.safeSpotCuboid = new Cuboid(this.safeSpotCorner1, this.safeSpotCorner2);
        } else {
            this.safeSpotCuboid = null;
        }
    }

    public boolean isInSafeSpot(Location location) {
        return this.safeSpotCuboid != null && location != null && this.safeSpotCuboid.contains(location);
    }

    public boolean isInSafeSpot(Block block) {
        return block != null && this.isInSafeSpot(block.getLocation());
    }

    public void setBuild(boolean build) {
        if (this.enabled) {
            throw new IllegalStateException("Cannot edit while arena is enabled.");
        }

        this.build = build;

        Set<NormalLadder> assignableLadders = this.getAssignableLadders();
        this.assignedLadders.removeIf(ladder -> !assignableLadders.contains(ladder));

        GUI ladderGUI = ArenaGUISetupManager.getGUI(this, GUIType.Arena_Ladders_Single);
        if (ladderGUI != null) {
            ladderGUI.update();
        }
    }
}
