package dev.nandi0813.practice.manager.fight.event.interfaces;

import dev.nandi0813.practice.manager.fight.event.runnables.DurationRunnable;
import dev.nandi0813.practice.manager.fight.event.runnables.StartRunnable;
import dev.nandi0813.practice.util.interfaces.Runnable;

/** An event played in rounds. A timer runs only once, so a finished one is replaced for the next round. */
public abstract class RoundEvent extends Event {

    private StartRunnable startRunnable;
    private DurationRunnable durationRunnable;

    protected RoundEvent(Object starter, EventData eventData) {
        super(starter, eventData);
    }

    @Override
    public StartRunnable getStartRunnable() {
        if (needsNew(startRunnable)) startRunnable = new StartRunnable(this);
        return startRunnable;
    }

    @Override
    public DurationRunnable getDurationRunnable() {
        if (needsNew(durationRunnable)) durationRunnable = new DurationRunnable(this);
        return durationRunnable;
    }

    private static boolean needsNew(Runnable timer) {
        return timer == null || (timer.isHasRun() && !timer.isRunning());
    }
}
