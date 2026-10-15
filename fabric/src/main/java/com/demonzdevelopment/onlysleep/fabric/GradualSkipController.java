package com.demonzdevelopment.onlysleep.fabric;

import com.demonzdevelopment.onlysleep.fabric.scheduler.TaskScheduler;
import com.demonzdevelopment.onlysleep.fabric.time.LevelTime;
import com.demonzdevelopment.onlysleep.fabric.util.NightMath;
import net.minecraft.server.level.ServerLevel;

final class GradualSkipController {

    private final TaskScheduler scheduler;
    private final SleepManager manager;
    private final SleepEffects effects;
    private final LevelTime time;

    GradualSkipController(TaskScheduler scheduler, SleepManager manager, SleepEffects effects, LevelTime time) {
        this.scheduler = scheduler;
        this.manager = manager;
        this.effects = effects;
        this.time = time;
    }

    TaskScheduler.Task schedule(ServerLevel level, long targetTime, int speed, Runnable onComplete) {
        final long startTime = time.dayTimeOf(level);
        final long totalDistance = NightMath.distanceTo(startTime, targetTime);

        if (totalDistance <= 0) {
            manager.finishSkipInstant(level, targetTime);
            if (onComplete != null) onComplete.run();
            return null;
        }

        final long[] covered = {0};

        final TaskScheduler.Task[] taskHolder = new TaskScheduler.Task[1];

        taskHolder[0] = scheduler.runTimer(1L, 1L, () -> {
            long now = time.dayTimeOf(level);
            long remaining = NightMath.distanceTo(now, targetTime);

            if (covered[0] >= totalDistance) {
                manager.finishSkipInstant(level, targetTime);
                if (taskHolder[0] != null) taskHolder[0].cancel();
                if (onComplete != null) onComplete.run();
                return;
            }
            if (manager.getSleepingCount(level) < manager.getRequiredSleepingCount(level)
                    && !manager.isSkipCompleting(level, targetTime)) {
                manager.cancelSkip(level);
                if (taskHolder[0] != null) taskHolder[0].cancel();
                return;
            }

            long step = Math.min(speed, remaining);
            time.setDayTime(level, (now + step) % LevelTime.DAY_LENGTH);
            covered[0] += step;

            manager.updateSleepStatus(level);

            if (totalDistance > 0) {
                effects.setBossBarProgress(level, (double) covered[0] / totalDistance);
            }
        });

        return taskHolder[0];
    }
}
