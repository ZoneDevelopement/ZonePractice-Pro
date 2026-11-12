package dev.nandi0813.practice.util.playerutil;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.nandi0813.practice.manager.profile.Profile;
import dev.nandi0813.practice.manager.profile.ProfileManager;
import dev.nandi0813.practice.manager.profile.enums.ProfileWorldTime;
import dev.nandi0813.practice.testkit.PluginTestBase;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

final class PlayerWorldTimeTest extends PluginTestBase {

    @Test
    void serverWorldTimeFollowsRealTime() {
        PlayerMock p = join("Erin");
        Profile profile = ProfileManager.getInstance().getProfile(p);
        profile.setWorldTime(ProfileWorldTime.SERVER);

        PlayerUtil.setPlayerWorldTime(p);

        assertTrue(p.isPlayerTimeRelative());
        assertEquals(0, p.getPlayerTime());
        quit(p);
    }

    @Test
    void fixedWorldTimePinsClientTime() {
        PlayerMock p = join("Frank");
        Profile profile = ProfileManager.getInstance().getProfile(p);
        profile.setWorldTime(ProfileWorldTime.NIGHT);

        PlayerUtil.setPlayerWorldTime(p);

        assertFalse(p.isPlayerTimeRelative());
        assertEquals(18000, p.getPlayerTime());
        quit(p);
    }
}
