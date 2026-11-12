package dev.nandi0813.practice.manager.bot;

import java.util.UUID;

public record BotPracticeResult(
        UUID token,
        UUID humanId,
        UUID sessionId,
        String ladderName,
        String arenaName,
        Reason reason,
        int winsNeeded,
        int humanWins,
        int botWins,
        int drawRounds,
        int liveTicks,
        int humanHits,
        int botHits,
        double humanDamage,
        double botDamage) {
    public enum Reason {
        HUMAN_WIN,
        BOT_WIN,
        TIMEOUT,
        FORFEIT,
        ADMIN_ABORT,
        PROVIDER_LOSS,
        SETUP_FAILED,
        SHUTDOWN
    }
}
