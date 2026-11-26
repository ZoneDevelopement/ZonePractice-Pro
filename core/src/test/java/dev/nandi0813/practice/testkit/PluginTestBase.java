package dev.nandi0813.practice.testkit;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

import com.github.retrooper.packetevents.PacketEvents;
import dev.nandi0813.practice.ZonePractice;
import java.io.InputStream;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.stream.Collectors;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.plugin.PluginDescriptionFile;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

@Tag("plugin")
public abstract class PluginTestBase {

    protected static TestServer server;
    protected static ZonePractice plugin;

    @BeforeAll
    static void bootPlugin() throws Exception {
        PacketEvents.setAPI(new StubPacketEvents());
        server = MockBukkit.mock(new TestServer());
        plugin = (ZonePractice) server.getPluginManager().loadPlugin(ZonePractice.class, description(), new Object[0]);
        // An existing ladders folder stops the bundled ladders from being copied; MockBukkit can't read their item
        // format.
        Files.createDirectories(plugin.getDataFolder().toPath().resolve("ladders"));
        server.getPluginManager().enablePlugin(plugin);
        long deadline = System.currentTimeMillis() + 30_000;
        while (!ZonePractice.isFullyLoaded()) {
            if (System.currentTimeMillis() > deadline)
                fail("Plugin did not finish loading: " + plugin.getStartUpProgress());
            server.getScheduler().performOneTick();
            Thread.sleep(5);
        }
        // Boot async tasks must finish before fixtures mutate the registries they iterate.
        for (int i = 0; i < 200 && server.getScheduler().getNumberOfQueuedAsyncTasks() > 0; i++) {
            Thread.sleep(5);
            server.getScheduler().performOneTick();
        }
        server.getScheduler().performOneTick();
    }

    @AfterAll
    static void shutdown() {
        MockBukkit.unmock();
    }

    // The real plugin.yml without depend: [packetevents], which isn't installed here.
    private static PluginDescriptionFile description() throws Exception {
        String text;
        try (InputStream in = PluginTestBase.class.getClassLoader().getResourceAsStream("plugin.yml")) {
            text = new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
        String withoutDepend =
                text.lines().filter(line -> !line.startsWith("depend:")).collect(Collectors.joining("\n"));
        return new PluginDescriptionFile(new StringReader(withoutDepend));
    }

    protected static void tick(int ticks) {
        for (int i = 0; i < ticks; i++) server.getScheduler().performOneTick();
    }

    protected static void tickUntil(BooleanSupplier condition, int maxTicks, String description) {
        for (int i = 0; i < maxTicks; i++) {
            if (condition.getAsBoolean()) return;
            tick(1);
            if (condition.getAsBoolean()) break;
            // Lets real-thread async work (e.g. event getNextFights) keep up with simulated ticks.
            try {
                Thread.sleep(1);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                break;
            }
        }
        assertTrue(condition.getAsBoolean(), description + " within " + maxTicks + " ticks");
    }

    protected static List<String> messages(PlayerMock player) {
        List<String> messages = new ArrayList<>();
        Component message;
        while ((message = player.nextComponentMessage()) != null)
            messages.add(PlainTextComponentSerializer.plainText().serialize(message));
        return messages;
    }

    protected static PlayerMock join(String name) {
        PlayerMock player = server.addPlayer(name);
        tick(2);
        return player;
    }

    protected static void quit(PlayerMock player) {
        player.disconnect();
        tick(10);
    }
}
