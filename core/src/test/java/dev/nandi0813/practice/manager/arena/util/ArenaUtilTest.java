package dev.nandi0813.practice.manager.arena.util;

import static org.junit.jupiter.api.Assertions.assertEquals;

import dev.nandi0813.practice.testkit.PluginTestBase;
import org.bukkit.Bukkit;
import org.bukkit.Difficulty;
import org.bukkit.World;
import org.bukkit.WorldCreator;
import org.junit.jupiter.api.Test;

final class ArenaUtilTest extends PluginTestBase {

    @Test
    void setGamerulesCopiesMainWorldDifficulty() {
        World main = Bukkit.getWorlds().getFirst();
        Difficulty saved = main.getDifficulty();
        try {
            main.setDifficulty(Difficulty.HARD);
            World world = server.createWorld(new WorldCreator("difficulty_test"));
            world.setDifficulty(Difficulty.PEACEFUL);

            ArenaUtil.setGamerules(world);

            assertEquals(Difficulty.HARD, world.getDifficulty());
        } finally {
            main.setDifficulty(saved);
        }
    }
}
