package dev.nandi0813.practice.manager.queue;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

final class QueueModesTest {

    private static final String SEP = "<dark_gray><st>------------------------";

    private static final List<String> ALL_STAT = List.of(
            SEP,
            "<yellow>Unranked Wins: <white>%unranked_wins%",
            "<yellow>Unranked Losses: <white>%unranked_losses%",
            "<yellow>Unranked W/L Ratio: <white>%unranked_w/l_ratio%",
            "",
            "<yellow>Ranked Wins: <white>%ranked_wins%",
            "<yellow>Ranked Losses: <white>%ranked_losses%",
            "<yellow>Ranked W/L Ratio: <white>%ranked_w/l_ratio%",
            "",
            "<yellow>Wins: <white>%global_wins%",
            "<yellow>Losses: <white>%global_losses%",
            "<yellow>W/L Ratio: <white>%w/l_ratio%",
            "",
            "<yellow>Global ELO: <white>%global_elo%",
            "<yellow>Division: %division%",
            SEP);

    @Test
    void resolveUnrankedKeepsUnrankedWhenBothOff() {
        assertTrue(QueueModes.resolveUnranked(false, false));
        assertFalse(QueueModes.resolveUnranked(true, false));
        assertTrue(QueueModes.resolveUnranked(false, true));
    }

    @Test
    void bothEnabledLeavesLoreEqual() {
        assertEquals(ALL_STAT, QueueModes.filterLore(ALL_STAT, true, true));
    }

    @Test
    void rankedOffRemovesRankedLinesAndTidiesBlanks() {
        List<String> out = QueueModes.filterLore(ALL_STAT, false, true);
        assertEquals(
                List.of(
                        SEP,
                        "<yellow>Unranked Wins: <white>%unranked_wins%",
                        "<yellow>Unranked Losses: <white>%unranked_losses%",
                        "<yellow>Unranked W/L Ratio: <white>%unranked_w/l_ratio%",
                        "",
                        "<yellow>Wins: <white>%global_wins%",
                        "<yellow>Losses: <white>%global_losses%",
                        "<yellow>W/L Ratio: <white>%w/l_ratio%",
                        "",
                        "<yellow>Division: %division%",
                        SEP),
                out);
    }

    @Test
    void unrankedOffRemovesUnrankedLinesAndFollowingBlank() {
        List<String> out = QueueModes.filterLore(ALL_STAT, true, false);
        assertEquals(
                List.of(
                        SEP,
                        "<yellow>Ranked Wins: <white>%ranked_wins%",
                        "<yellow>Ranked Losses: <white>%ranked_losses%",
                        "<yellow>Ranked W/L Ratio: <white>%ranked_w/l_ratio%",
                        "",
                        "<yellow>Wins: <white>%global_wins%",
                        "<yellow>Losses: <white>%global_losses%",
                        "<yellow>W/L Ratio: <white>%w/l_ratio%",
                        "",
                        "<yellow>Global ELO: <white>%global_elo%",
                        "<yellow>Division: %division%",
                        SEP),
                out);
    }

    @Test
    void nullLoreIsReturnedAsIs() {
        assertEquals(null, QueueModes.filterLore(null, false, true));
    }
}
