package dev.nandi0813.practice.manager.arena.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

import dev.nandi0813.practice.manager.backend.ConfigManager;
import dev.nandi0813.practice.testkit.PluginTestBase;
import dev.nandi0813.practice.testkit.TestWorld;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import org.bukkit.Bukkit;
import org.bukkit.Difficulty;
import org.bukkit.World;
import org.bukkit.WorldCreator;
import org.junit.jupiter.api.Test;

final class ArenaUtilTest extends PluginTestBase {

    @Test
    void setGamerulesKeepsDifficulty() {
        World main = Bukkit.getWorlds().getFirst();
        Difficulty saved = main.getDifficulty();
        try {
            main.setDifficulty(Difficulty.PEACEFUL);
            World world = server.createWorld(new WorldCreator("difficulty_test"));
            world.setDifficulty(Difficulty.HARD);

            ArenaUtil.setGamerules(world);

            assertEquals(Difficulty.HARD, world.getDifficulty());
        } finally {
            main.setDifficulty(saved);
        }
    }

    @Test
    void newWorldStartsOnMainDifficulty() throws IOException {
        World main = Bukkit.getWorlds().getFirst();
        Difficulty saved = main.getDifficulty();
        File folder = new File(Bukkit.getWorldContainer(), "fresh_test");
        File difficultyFile = new File(folder, "zpp_difficulty");
        try {
            folder.mkdirs();
            main.setDifficulty(Difficulty.HARD);

            World world = ArenaUtil.createEmptyWorld("fresh_test");

            assertEquals(Difficulty.HARD, world.getDifficulty());
            assertEquals("HARD", Files.readString(difficultyFile.toPath()));
        } finally {
            main.setDifficulty(saved);
            difficultyFile.delete();
            folder.delete();
        }
    }

    @Test
    void savedDifficultyIsRestored() throws IOException {
        World main = Bukkit.getWorlds().getFirst();
        Difficulty saved = main.getDifficulty();
        File folder = new File(Bukkit.getWorldContainer(), "saved_test");
        File levelDat = new File(folder, "level.dat");
        File difficultyFile = new File(folder, "zpp_difficulty");
        try {
            folder.mkdirs();
            levelDat.createNewFile();
            Files.writeString(difficultyFile.toPath(), "PEACEFUL");
            main.setDifficulty(Difficulty.HARD);

            World world = ArenaUtil.createEmptyWorld("saved_test");

            assertEquals(Difficulty.PEACEFUL, world.getDifficulty());
        } finally {
            main.setDifficulty(saved);
            difficultyFile.delete();
            levelDat.delete();
            folder.delete();
        }
    }

    @Test
    void saveDifficultyWritesFile() throws IOException {
        World world = ArenaUtil.createEmptyWorld("save_test");
        File folder = new File(Bukkit.getWorldContainer(), "save_test");
        File difficultyFile = new File(folder, "zpp_difficulty");
        try {
            folder.mkdirs();
            world.setDifficulty(Difficulty.PEACEFUL);

            ArenaUtil.saveDifficulty(world);

            assertEquals("PEACEFUL", Files.readString(difficultyFile.toPath()));
        } finally {
            difficultyFile.delete();
            folder.delete();
        }
    }

    @Test
    void existingWorldKeepsItsDifficulty() throws IOException {
        World main = Bukkit.getWorlds().getFirst();
        Difficulty saved = main.getDifficulty();
        File folder = new File(Bukkit.getWorldContainer(), "existing_test");
        File levelDat = new File(folder, "level.dat");
        File difficultyFile = new File(folder, "zpp_difficulty");
        try {
            folder.mkdirs();
            levelDat.createNewFile();
            main.setDifficulty(Difficulty.HARD);

            World world = ArenaUtil.createEmptyWorld("existing_test");

            assertNotEquals(Difficulty.HARD, world.getDifficulty());
            assertEquals(world.getDifficulty().name(), Files.readString(difficultyFile.toPath()));
        } finally {
            main.setDifficulty(saved);
            difficultyFile.delete();
            levelDat.delete();
            folder.delete();
        }
    }

    @Test
    void distancesApplyOnlyInRange() {
        TestWorld world = (TestWorld) ArenaWorldUtil.getArenasWorld();
        int simulation = world.getSimulationDistance();
        try {
            ConfigManager.getConfig().set("ARENA.VIEW-DISTANCE", 6);
            ConfigManager.getConfig().set("ARENA.SIMULATION-DISTANCE", -1);

            ArenaUtil.applyDistances(world);

            assertEquals(6, world.getViewDistance());
            assertEquals(simulation, world.getSimulationDistance());
        } finally {
            ConfigManager.getConfig().set("ARENA.VIEW-DISTANCE", -1);
            ConfigManager.getConfig().set("ARENA.SIMULATION-DISTANCE", -1);
        }
    }
}
