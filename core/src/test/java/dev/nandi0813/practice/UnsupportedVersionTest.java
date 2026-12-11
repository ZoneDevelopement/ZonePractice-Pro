package dev.nandi0813.practice;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertFalse;

import com.github.retrooper.packetevents.PacketEvents;
import dev.nandi0813.practice.testkit.PluginTestBase;
import dev.nandi0813.practice.testkit.StubPacketEvents;
import dev.nandi0813.practice.testkit.TestServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;

@Tag("plugin")
final class UnsupportedVersionTest {

    @AfterEach
    void unmock() {
        MockBukkit.unmock();
    }

    @Test
    void disablesWithoutErrorOnUnsupportedVersion() throws Exception {
        PacketEvents.setAPI(new StubPacketEvents());
        ServerMock server = MockBukkit.mock(new TestServer() {
            @Override
            public String getVersion() {
                return "git-Paper-1 (MC: 99.1)";
            }
        });
        ZonePractice plugin = (ZonePractice)
                server.getPluginManager().loadPlugin(ZonePractice.class, PluginTestBase.description(), new Object[0]);
        assertDoesNotThrow(() -> server.getPluginManager().enablePlugin(plugin));
        assertFalse(plugin.isEnabled());
    }
}
