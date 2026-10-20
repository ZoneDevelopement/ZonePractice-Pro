package dev.nandi0813.practice.manager.fight.util;

import dev.nandi0813.practice.ZonePractice;
import dev.nandi0813.practice.manager.backend.ConfigManager;
import dev.nandi0813.practice.manager.backend.LanguageManager;
import dev.nandi0813.practice.manager.fight.match.util.TitleUtil;
import dev.nandi0813.practice.util.Common;
import dev.nandi0813.practice.util.fightmapchange.FightChangeOptimized;
import java.util.Collection;
import java.util.function.Supplier;
import net.kyori.adventure.text.Component;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitRunnable;

/** Shows a "resetting" title with the restore progress until an arena rollback finishes. */
public final class RollbackTitle extends BukkitRunnable {

    private final FightChangeOptimized fightChange;
    private final Supplier<Collection<Player>> viewers;

    private RollbackTitle(FightChangeOptimized fightChange, Supplier<Collection<Player>> viewers) {
        this.fightChange = fightChange;
        this.viewers = viewers;
    }

    /** Call right before the rollback starts. Does nothing when there is nothing to restore. */
    public static void start(FightChangeOptimized fightChange, Supplier<Collection<Player>> viewers) {
        if (fightChange == null || !fightChange.hasBlockChanges()) return;
        if (!ConfigManager.getBoolean("MATCH-SETTINGS.ROLLBACK.PROGRESS-TITLE")) return;
        if (!ZonePractice.getInstance().isEnabled()) return;

        new RollbackTitle(fightChange, viewers).runTaskTimer(ZonePractice.getInstance(), 5L, 10L);
    }

    @Override
    public void run() {
        boolean done = !fightChange.isRollingBack();
        int progress = done ? 100 : fightChange.getRollbackProgress();

        Component title = Common.deserializeMiniMessage(LanguageManager.getString("ARENA-RESET.TITLE"));
        Component subtitle = Common.deserializeMiniMessage(
                LanguageManager.getString("ARENA-RESET.SUBTITLE").replace("%progress%", String.valueOf(progress)));

        for (Player player : viewers.get()) {
            if (player != null && player.isOnline()) {
                TitleUtil.sendTitle(player, title, subtitle, 0, 1000, done ? 500 : 0);
            }
        }

        if (done) cancel();
    }
}
