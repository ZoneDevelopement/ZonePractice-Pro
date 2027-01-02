package dev.nandi0813.practice.manager.queue;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

import dev.nandi0813.api.ZonePracticeApi;
import dev.nandi0813.practice.manager.backend.ConfigManager;
import dev.nandi0813.practice.manager.ladder.abstraction.normal.NormalLadder;
import dev.nandi0813.practice.manager.ladder.enums.LadderType;
import dev.nandi0813.practice.manager.ladder.enums.WeightClassType;
import dev.nandi0813.practice.testkit.Fixtures;
import dev.nandi0813.practice.testkit.PluginTestBase;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

final class QueueModesPluginTest extends PluginTestBase {

    private static final String RANKED = "QUEUE.RANKED.ENABLED";
    private static final String UNRANKED = "QUEUE.UNRANKED.ENABLED";

    static NormalLadder ladder;

    @BeforeAll
    static void setUpLadderAndArena() {
        ladder = Fixtures.ladder("QMSword", LadderType.BASIC, WeightClassType.UNRANKED_AND_RANKED);
        Fixtures.arena("QMArena", ladder);
    }

    @AfterEach
    void resetConfig() {
        ConfigManager.getConfig().set(RANKED, true);
        ConfigManager.getConfig().set(UNRANKED, true);
    }

    @Test
    void rankedOffBlocksRankedQueueAndApiButKeepsUnranked() {
        ConfigManager.getConfig().set(RANKED, false);
        PlayerMock player = join("QMRankedOff");
        player.addAttachment(plugin, "zpp.bypass.ranked.requirements", true);

        QueueManager.getInstance().createRankedQueue(player, ladder);
        assertNull(QueueManager.getInstance().getQueue(player));

        assertFalse(ZonePracticeApi.getInstance().queuePlayer(player, "QMSword", true, false));
        assertNull(QueueManager.getInstance().getQueue(player));

        QueueManager.getInstance().createUnrankedQueue(player, ladder);
        assertNotNull(QueueManager.getInstance().getQueue(player));
        quit(player);
    }

    @Test
    void unrankedOffBlocksUnrankedQueue() {
        ConfigManager.getConfig().set(UNRANKED, false);
        PlayerMock player = join("QMUnrankedOff");

        QueueManager.getInstance().createUnrankedQueue(player, ladder);
        assertNull(QueueManager.getInstance().getQueue(player));
        assertFalse(ZonePracticeApi.getInstance().queuePlayer(player, "QMSword", false, false));
        quit(player);
    }
}
