package dev.nandi0813.practice.manager.fight.ffa.game;

import dev.nandi0813.practice.ZonePractice;
import dev.nandi0813.practice.manager.backend.ConfigManager;
import dev.nandi0813.practice.util.PermanentConfig;
import dev.nandi0813.practice.util.fightmapchange.FightChangeOptimized;
import dev.nandi0813.practice.util.interfaces.Runnable;
import lombok.Getter;
import org.bukkit.Bukkit;

@Getter
public class BuildRollback extends Runnable {

    private static final int ROLLBACK_SECONDS = ConfigManager.getInt("FFA.ROLLBACK.SECONDS");

    private final FightChangeOptimized fightChange;
    private final java.lang.Runnable onRollbackStart;
    private final java.lang.Runnable onRollbackComplete;
    private final java.lang.Runnable onRollbackFailed;

    public BuildRollback(
            FightChangeOptimized fightChange,
            java.lang.Runnable onRollbackStart,
            java.lang.Runnable onRollbackComplete,
            java.lang.Runnable onRollbackFailed) {
        super(20L, 20L, false);
        this.fightChange = fightChange;
        this.onRollbackStart = onRollbackStart;
        this.onRollbackComplete = onRollbackComplete;
        this.onRollbackFailed = onRollbackFailed;
        this.seconds = ROLLBACK_SECONDS;
    }

    @Override
    public void run() {
        if (seconds == 0) {
            this.rollback();
        }

        seconds--;
    }

    @Override
    public void cancel() {
        if (!running) return;

        running = false;
        Bukkit.getScheduler().cancelTask(this.getTaskId());

        this.rollback(false);
    }

    public void rollback() {
        rollback(true);
    }

    private void rollback(boolean notifyStart) {
        this.seconds = ROLLBACK_SECONDS;

        if (ZonePractice.getInstance().isEnabled()) {
            if (notifyStart && onRollbackStart != null) onRollbackStart.run();

            fightChange.rollback(
                    PermanentConfig.MATCH_ROLLBACK_MAX_CHECKS,
                    PermanentConfig.MATCH_ROLLBACK_MAX_CHANGES,
                    onRollbackComplete,
                    onRollbackFailed);
        } else {
            fightChange.quickRollback();
            if (onRollbackComplete != null) {
                onRollbackComplete.run();
            }
        }
    }
}
