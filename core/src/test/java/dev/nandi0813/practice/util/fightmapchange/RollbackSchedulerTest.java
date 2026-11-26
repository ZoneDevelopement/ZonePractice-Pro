package dev.nandi0813.practice.util.fightmapchange;

import static org.junit.jupiter.api.Assertions.assertEquals;

import dev.nandi0813.practice.testkit.PluginTestBase;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

final class RollbackSchedulerTest extends PluginTestBase {

    private static final int JOBS = 5;
    private static final int TICKS = 5;

    record Run(int tick, boolean guaranteed) {}

    @AfterEach
    void clearJobs() {
        RollbackScheduler.clear();
        RollbackScheduler.budgetNanos = RollbackScheduler.DEFAULT_BUDGET_NANOS;
    }

    @Test
    void everyJobGetsOneGuaranteedTurnPerTick() {
        int[] now = {0};
        List<List<Run>> runs = new ArrayList<>();
        for (int j = 0; j < JOBS; j++) {
            List<Run> job = new ArrayList<>();
            runs.add(job);
            RollbackScheduler.add((tickStart, guaranteed) -> job.add(new Run(now[0], guaranteed)));
        }

        for (int t = 1; t <= TICKS; t++) {
            now[0] = t;
            tick(1);
        }

        for (int t = 1; t <= TICKS; t++) {
            int tick = t;
            long guaranteed = runs.stream()
                    .flatMap(List::stream)
                    .filter(run -> run.tick() == tick && run.guaranteed())
                    .count();
            assertEquals(1, guaranteed, "exactly one guaranteed run in tick " + t);
        }
        for (List<Run> job : runs) {
            assertEquals(1, job.stream().filter(Run::guaranteed).count(), "each job guaranteed once");
        }
    }
}
