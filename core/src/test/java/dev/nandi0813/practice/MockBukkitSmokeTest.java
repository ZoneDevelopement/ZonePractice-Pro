package dev.nandi0813.practice;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

final class MockBukkitSmokeTest {

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    @Test
    void serverStartsAndPlayersJoin() {
        ServerMock server = MockBukkit.mock();
        PlayerMock player = server.addPlayer("Tester");
        assertTrue(player.isOnline());
        assertEquals(1, server.getOnlinePlayers().size());
    }
}
