package dev.nandi0813.practice.listener;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.nandi0813.practice.manager.profile.Profile;
import dev.nandi0813.practice.manager.profile.ProfileManager;
import dev.nandi0813.practice.manager.profile.enums.ProfileStatus;
import dev.nandi0813.practice.testkit.PluginTestBase;
import dev.nandi0813.practice.testkit.TestPlayer;
import java.util.Arrays;
import java.util.Objects;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

final class PlayerLifecycleTest extends PluginTestBase {

    @Test
    void joinCreatesLobbyProfileWithLobbyItems() {
        PlayerMock p = join("Alice");
        Profile profile = ProfileManager.getInstance().getProfile(p);
        assertNotNull(profile);
        assertEquals(ProfileStatus.LOBBY, profile.getStatus());
        assertTrue(Arrays.stream(p.getInventory().getContents()).anyMatch(Objects::nonNull), "lobby items");
        quit(p);
    }

    @Test
    void quitMarksProfileOffline() {
        PlayerMock p = join("Bob");
        UUID uuid = p.getUniqueId();
        quit(p);
        assertEquals(
                ProfileStatus.OFFLINE,
                ProfileManager.getInstance().getProfile(uuid).getStatus());
        assertFalse(StatisticListener.CPS.containsKey(p));
    }

    @Test
    void sameNameWithDifferentUuidIsKicked() {
        PlayerMock first = join("Carol");
        TestPlayer impostor = new TestPlayer(server, "carol", UUID.randomUUID());
        server.addPlayer(impostor);
        tick(2);
        assertTrue(first.isOnline());
        assertFalse(impostor.isOnline());
        quit(first);
    }

    @Test
    void reconnectWithSameUuidIsAllowed() {
        PlayerMock p = join("Dave");
        quit(p);
        PlayerMock again = join("Dave");
        assertTrue(again.isOnline());
        assertEquals(
                ProfileStatus.LOBBY,
                ProfileManager.getInstance().getProfile(again).getStatus());
        quit(again);
    }
}
