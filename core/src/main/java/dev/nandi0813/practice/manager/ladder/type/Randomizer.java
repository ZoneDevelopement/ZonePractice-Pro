package dev.nandi0813.practice.manager.ladder.type;

import dev.nandi0813.practice.manager.fight.match.Match;
import dev.nandi0813.practice.manager.ladder.LadderManager;
import dev.nandi0813.practice.manager.ladder.abstraction.interfaces.CustomConfig;
import dev.nandi0813.practice.manager.ladder.abstraction.interfaces.LadderHandle;
import dev.nandi0813.practice.manager.ladder.abstraction.normal.NormalLadder;
import dev.nandi0813.practice.manager.ladder.enums.LadderType;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;
import lombok.Getter;
import lombok.Setter;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.event.Event;
import org.jetbrains.annotations.Nullable;

public class Randomizer extends NormalLadder implements CustomConfig, LadderHandle {

    public static final int MAX_WEIGHT = 100;

    private static final String SHARED_KIT_PATH = "settings.randomizer.shared-kit";
    private static final String POOL_PATH = "randomizer-pool";

    // No field initializers: NormalLadder's constructor loads the config before they would run.
    @Getter
    @Setter
    private boolean sharedKit;

    private Map<String, Integer> pool;

    public Randomizer(String name, LadderType type) {
        super(name, type);
    }

    /** Ladders whose default kit can be rolled: Basic and Build ladders with a kit. */
    public static boolean isPoolable(NormalLadder ladder) {
        return (ladder.getType() == LadderType.BASIC || ladder.getType() == LadderType.BUILD)
                && ladder.getKitData().isSet();
    }

    private Map<String, Integer> pool() {
        if (pool == null) pool = new LinkedHashMap<>();
        return pool;
    }

    public int getWeight(NormalLadder ladder) {
        return pool().getOrDefault(ladder.getName(), 0);
    }

    public void setWeight(NormalLadder ladder, int weight) {
        int clamped = Math.max(0, Math.min(MAX_WEIGHT, weight));
        if (clamped == 0) pool().remove(ladder.getName());
        else pool().put(ladder.getName(), clamped);
    }

    /** Pool ladders that still exist and can give a kit, with their weights. */
    public Map<NormalLadder, Integer> getPoolLadders() {
        Map<NormalLadder, Integer> ladders = new LinkedHashMap<>();
        for (Map.Entry<String, Integer> entry : pool().entrySet()) {
            NormalLadder ladder = LadderManager.getInstance().getLadder(entry.getKey());
            if (ladder != null && isPoolable(ladder)) ladders.put(ladder, entry.getValue());
        }
        return ladders;
    }

    public @Nullable NormalLadder rollLadder() {
        Map<NormalLadder, Integer> ladders = getPoolLadders();
        int total = 0;
        for (int weight : ladders.values()) total += weight;
        if (total <= 0) return null;

        int roll = ThreadLocalRandom.current().nextInt(total);
        for (Map.Entry<NormalLadder, Integer> entry : ladders.entrySet()) {
            roll -= entry.getValue();
            if (roll < 0) return entry.getKey();
        }
        return null;
    }

    @Override
    public boolean isEditable() {
        return false;
    }

    // Pool ladders may not be loaded yet when this runs at startup, so only the stored entries are checked.
    @Override
    public boolean isReadyToEnable() {
        return icon != null && !pool().isEmpty();
    }

    @Override
    public void setCustomConfig(YamlConfiguration config) {
        config.set(SHARED_KIT_PATH, sharedKit);
        config.set(POOL_PATH, null);
        for (Map.Entry<String, Integer> entry : pool().entrySet())
            config.set(POOL_PATH + "." + entry.getKey(), entry.getValue());
    }

    @Override
    public void getCustomConfig(YamlConfiguration config) {
        sharedKit = config.getBoolean(SHARED_KIT_PATH, false);
        pool = new LinkedHashMap<>();
        ConfigurationSection section = config.getConfigurationSection(POOL_PATH);
        if (section == null) return;
        for (String key : section.getKeys(false)) {
            int weight = Math.min(MAX_WEIGHT, section.getInt(key));
            if (weight > 0) pool.put(key, weight);
        }
    }

    @Override
    public boolean handleEvents(Event e, Match match) {
        return false;
    }
}
