package dev.nandi0813.practice.manager.backend;

import dev.nandi0813.practice.ZonePractice;
import dev.nandi0813.practice.manager.gui.GUIItem;
import dev.nandi0813.practice.util.Common;
import java.io.File;
import java.io.IOException;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import lombok.Getter;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.inventory.ItemStack;

@Getter
public abstract class ConfigFile {

    protected final String fileName;

    protected final File file;
    protected final YamlConfiguration config;

    protected ConfigFile(String path, String fileName) {
        this.fileName = fileName;

        this.file = new File(ZonePractice.getInstance().getDataFolder() + path, fileName + ".yml");
        this.config = new YamlConfiguration();
        replaceContents(YamlConfiguration.loadConfiguration(file));
    }

    public abstract void setData();

    public abstract void getData();

    public void reloadFile() {
        try {
            YamlConfiguration parsed = new YamlConfiguration();
            parsed.load(file);
            replaceContents(parsed);
        } catch (IOException | InvalidConfigurationException e) {
            Common.sendConsoleMMMessage("<red>Error: " + e.getMessage());
        }
    }

    // Paper's YamlConstructor keeps every parsed node while its YamlConfiguration lives and adds more on each load,
    // so files are parsed into a throwaway instance and copied into the long-lived one.
    private void replaceContents(YamlConfiguration parsed) {
        for (String key : config.getKeys(false)) config.set(key, null);
        copySection(parsed, config);
        config.options().setHeader(parsed.options().getHeader());
        config.options().setFooter(parsed.options().getFooter());
    }

    private static void copySection(ConfigurationSection from, ConfigurationSection to) {
        for (String key : from.getKeys(false)) {
            Object value = from.get(key);
            if (value instanceof ConfigurationSection section) copySection(section, to.createSection(key));
            else to.set(key, value);
            to.setComments(key, from.getComments(key));
            to.setInlineComments(key, from.getInlineComments(key));
        }
    }

    public void saveFile() {
        try {
            config.save(file);
        } catch (IOException e) {
            Common.sendConsoleMMMessage("<red>Error: " + e.getMessage());
        }
    }

    public Object get(String loc) {
        return config.get(loc);
    }

    public String getString(String loc) {
        return config.getString(loc);
    }

    public boolean getBoolean(String loc) {
        return config.getBoolean(loc);
    }

    public int getInt(String loc) {
        return config.getInt(loc);
    }

    public double getDouble(String loc) {
        return config.getDouble(loc);
    }

    public Set<String> getConfigSectionKeys(String loc) {
        return Objects.requireNonNull(config.getConfigurationSection(loc)).getKeys(false);
    }

    public boolean isList(String loc) {
        return config.isList(loc);
    }

    public List<String> getList(String loc) {
        return config.getStringList(loc);
    }

    public ItemStack getItemStack(String loc) {
        return config.getItemStack(loc);
    }

    public GUIItem getGuiItem(String loc) {
        return BackendUtil.getGuiItem(config, loc);
    }
}
