package dev.nandi0813.practice;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.nandi0813.practice.manager.backend.LanguageManager;
import dev.nandi0813.practice.testkit.PluginTestBase;
import java.io.File;
import java.util.List;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.event.HandlerList;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

final class ReloadTest extends PluginTestBase {

    private static int listenerCount() {
        return HandlerList.getRegisteredListeners(plugin).size();
    }

    private static long taskCount() {
        return server.getScheduler().getPendingTasks().stream()
                .filter(task -> task.getOwner() == plugin)
                .count();
    }

    private static void reload(PlayerMock player) {
        messages(player);
        player.performCommand("practice reload");
        tick(5);
        List<String> chat = messages(player);
        assertTrue(
                chat.stream().anyMatch(s -> s.contains("Practice config files have been reloaded.")),
                "reload succeeded: " + chat);
    }

    @Test
    void reloadDoesNotDuplicateListenersOrTasks() {
        PlayerMock player = join("ReloadOp");
        player.setOp(true);
        tick(400);
        int listeners = listenerCount();
        long tasks = taskCount();
        reload(player);
        reload(player);
        tick(20);
        assertEquals(listeners, listenerCount(), "listeners");
        assertEquals(tasks, taskCount(), "scheduler tasks");
        quit(player);
    }

    @Test
    void reloadAppliesAnEditedLanguageValue() throws Exception {
        PlayerMock player = join("ReloadLang");
        player.setOp(true);
        File file = new File(plugin.getDataFolder(), "language.yml");
        YamlConfiguration yaml = YamlConfiguration.loadConfiguration(file);
        yaml.set("CANT-USE-CONSOLE", "<red>Edited by test");
        yaml.save(file);
        reload(player);
        assertEquals("<red>Edited by test", LanguageManager.getString("CANT-USE-CONSOLE"));
        quit(player);
    }
}
