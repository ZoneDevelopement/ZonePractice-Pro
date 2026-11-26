package dev.nandi0813.practice.util;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

final class StatisticUtilTest {

    @Test
    void progressBar() {
        String bar = "┃";
        assertEquals("<bold><gray><bold>" + bar.repeat(10), StatisticUtil.getProgressBar(0));
        assertEquals("<bold>" + bar.repeat(10), StatisticUtil.getProgressBar(100));
        assertEquals("<bold>" + bar.repeat(5) + "<gray><bold>" + bar.repeat(5), StatisticUtil.getProgressBar(55));
        assertEquals("<bold>" + bar.repeat(5) + "<gray><bold>" + bar.repeat(5), StatisticUtil.getProgressBar(59.9));
    }
}
