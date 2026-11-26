package dev.nandi0813.practice.manager.fight.match.runnable.round;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.nandi0813.practice.testkit.PluginTestBase;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

final class RoundStartRunnableTest extends PluginTestBase {

    @Test
    void allVotedRequiresEveryPlayer() {
        PlayerMock a = join("RsrA");
        PlayerMock b = join("RsrB");
        List<Player> players = List.of(a, b);

        assertTrue(RoundStartRunnable.allVoted(Set.of(a.getUniqueId(), b.getUniqueId()), players));
        assertFalse(RoundStartRunnable.allVoted(Set.of(a.getUniqueId()), players), "one missing vote");
        assertFalse(
                RoundStartRunnable.allVoted(Set.of(a.getUniqueId(), UUID.randomUUID()), players),
                "votes from non-players are ignored");

        quit(a);
        quit(b);
    }
}
