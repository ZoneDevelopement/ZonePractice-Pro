package dev.nandi0813.practice.manager.profile.cosmetics.deatheffect;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerParticle;
import dev.nandi0813.practice.testkit.PluginTestBase;
import dev.nandi0813.practice.testkit.StubPacketEvents;
import java.util.ArrayList;
import java.util.List;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

final class DeathEffectTest extends PluginTestBase {

    private static String takeBurst(PlayerMock player) {
        long particles = new ArrayList<>(StubPacketEvents.SENT)
                .stream()
                        .filter(sent -> sent.receiver() == player && sent.packet() instanceof WrapperPlayServerParticle)
                        .count();
        int sounds = player.getHeardSounds().size();
        player.getHeardSounds().clear();
        return particles + "/" + sounds;
    }

    @Test
    void lightningBurstsFilterViewersAgain() {
        PlayerMock stays = join("DeStays");
        PlayerMock leaves = join("DeLeaves");
        List<Player> recipients = new ArrayList<>(List.of(stays, leaves));
        stays.getHeardSounds().clear();
        leaves.getHeardSounds().clear();

        List<String> staysLog = new ArrayList<>();
        List<String> leavesLog = new ArrayList<>();
        StubPacketEvents.SENT.clear();
        DeathEffect.LIGHTNING.play(stays.getLocation(), recipients);
        for (int i = 0; i < 6; i++) {
            staysLog.add(takeBurst(stays));
            leavesLog.add(takeBurst(leaves));
            StubPacketEvents.SENT.clear();
            if (i == 2) recipients.remove(leaves);
            tick(1);
        }

        assertEquals(List.of("3/2", "0/0", "3/1", "0/0", "2/1", "0/0"), staysLog);
        assertEquals(List.of("3/2", "0/0", "3/1", "0/0", "0/0", "0/0"), leavesLog);
        quit(stays);
        quit(leaves);
    }
}
