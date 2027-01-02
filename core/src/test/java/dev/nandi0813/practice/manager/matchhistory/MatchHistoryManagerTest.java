package dev.nandi0813.practice.manager.matchhistory;

import static org.junit.jupiter.api.Assertions.assertEquals;

import dev.nandi0813.practice.testkit.PluginTestBase;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;

final class MatchHistoryManagerTest extends PluginTestBase {

    @Test
    void firstSaveAfterRestartKeepsOlderMatches() throws Exception {
        UUID player = UUID.randomUUID();
        UUID opponent = UUID.randomUUID();
        // Written by "the previous run": on disk, but not in the manager's cache.
        new MatchHistory(player)
                .getFile()
                .saveMatch(new MatchHistoryEntry(
                        -1, player, opponent, "A", "B", "Old", "arena", 1, 0, 20, 0, player, 10, 1L));

        MatchHistoryManager manager = MatchHistoryManager.getInstance();
        manager.saveMatchAsync(player, opponent, "A", "B", "New", "arena", 1, 0, 20, 0, player, 10);
        for (int i = 0;
                i < 200 && manager.getMatchHistory(opponent).getMatches().isEmpty();
                i++) Thread.sleep(10);

        List<MatchHistoryEntry> history = manager.loadHistoryAsync(player).get(5, TimeUnit.SECONDS);
        assertEquals(
                List.of("New", "Old"),
                history.stream().map(MatchHistoryEntry::getKitName).toList());
    }
}
