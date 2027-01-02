package dev.nandi0813.practice.command;

import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.nandi0813.practice.testkit.PluginTestBase;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import org.bukkit.command.PluginCommand;
import org.bukkit.command.TabCompleter;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

final class CommandMatrixTest extends PluginTestBase {

    private static int counter = 0;

    private static PlayerMock fresh(boolean op) {
        PlayerMock player = join("Cmd" + counter++);
        player.setOp(op);
        return player;
    }

    private static List<String> commands() {
        return plugin.getDescription().getCommands().keySet().stream().sorted().toList();
    }

    private static void run(List<String> failures, String label, Runnable action) {
        try {
            action.run();
            tick(2);
        } catch (Throwable t) {
            Throwable root = t;
            while (root.getCause() != null) root = root.getCause();
            String at = Arrays.stream(root.getStackTrace())
                    .filter(f -> f.getClassName().startsWith("dev.nandi0813"))
                    .findFirst()
                    .map(StackTraceElement::toString)
                    .orElse("?");
            failures.add(label + " -> " + root + " at " + at);
        }
    }

    private static List<String> complete(
            List<String> failures, String label, PlayerMock player, PluginCommand command, String... args) {
        try {
            List<String> result = command.tabComplete(player, command.getName(), args);
            if (result == null) {
                failures.add(label + " -> tab completion returned null");
                return List.of();
            }
            if (result.stream().anyMatch(java.util.Objects::isNull))
                failures.add(label + " -> tab completion contains null");
            return result;
        } catch (Throwable t) {
            Throwable root = t;
            while (root.getCause() != null) root = root.getCause();
            failures.add(label + " (tab) -> " + root);
            return List.of();
        }
    }

    @Test
    void everyCommandRunsWithoutPermission() {
        List<String> failures = new ArrayList<>();
        for (String name : commands()) {
            PlayerMock player = fresh(false);
            run(failures, "/" + name, () -> player.performCommand(name));
            run(failures, "/" + name + " help", () -> player.performCommand(name + " help"));
            player.closeInventory();
            quit(player);
        }
        assertTrue(failures.isEmpty(), String.join("\n", failures));
    }

    @Test
    void everySubcommandRunsForAnOp() {
        List<String> failures = new ArrayList<>();
        for (String name : commands()) {
            PlayerMock player = fresh(true);
            PluginCommand command = plugin.getCommand(name);
            run(failures, "/" + name, () -> player.performCommand(name));
            // Commands without a completer fall back to player-name completion, which MockBukkit doesn't implement.
            boolean hasCompleter = command.getTabCompleter() != null || command.getExecutor() instanceof TabCompleter;
            List<String> subs = hasCompleter ? complete(failures, "/" + name, player, command, "") : List.of();
            for (String sub : subs) {
                run(failures, "/" + name + " " + sub, () -> player.performCommand(name + " " + sub));
                complete(failures, "/" + name + " " + sub, player, command, sub, "");
                player.closeInventory();
            }
            player.closeInventory();
            quit(player);
        }
        assertTrue(failures.isEmpty(), String.join("\n", failures));
    }

    @Test
    void dailyLimitCommandsRejectTextAsNumber() {
        List<String> failures = new ArrayList<>();
        PlayerMock player = fresh(true);
        for (String mode : List.of("ranked", "unranked")) {
            String command = "practice " + mode + " add " + player.getName() + " abc";
            run(failures, "/" + command, () -> player.performCommand(command));
            run(failures, "console /" + command, () -> server.dispatchCommand(server.getConsoleSender(), command));
        }
        quit(player);
        assertTrue(failures.isEmpty(), String.join("\n", failures));
    }

    @Test
    void staffStopAndForceEndSuggestPlayers() {
        List<String> failures = new ArrayList<>();
        PlayerMock player = fresh(true);
        PluginCommand staff = plugin.getCommand("staff");
        for (String sub : List.of("stop", "forceend"))
            assertTrue(
                    complete(failures, "/staff " + sub, player, staff, sub, "").contains(player.getName()), sub);
        quit(player);
        assertTrue(failures.isEmpty(), String.join("\n", failures));
    }

    @Test
    void everyCommandRunsFromTheConsole() {
        List<String> failures = new ArrayList<>();
        for (String name : commands()) {
            run(failures, "console /" + name, () -> server.dispatchCommand(server.getConsoleSender(), name));
            run(
                    failures,
                    "console /" + name + " help",
                    () -> server.dispatchCommand(server.getConsoleSender(), name + " help"));
        }
        assertTrue(failures.isEmpty(), String.join("\n", failures));
    }
}
