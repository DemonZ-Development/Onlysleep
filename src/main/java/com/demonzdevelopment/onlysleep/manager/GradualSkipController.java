package com.demonzdevelopment.onlysleep.manager;

import com.demonzdevelopment.onlysleep.Onlysleep;
import com.demonzdevelopment.onlysleep.common.SleepMath;
import com.demonzdevelopment.onlysleep.util.SchedulerAdapter;
import com.demonzdevelopment.onlysleep.util.SchedulerAdapter.ScheduledTask;
import org.bukkit.World;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

final class GradualSkipController {

    private final Onlysleep plugin;
    private final SkipCoordinator coordinator;
    private final SleepEffects effects;
    private final Map<World, Integer> totalStepsByWorld = new ConcurrentHashMap<>();

    GradualSkipController(Onlysleep plugin, SkipCoordinator coordinator, SleepEffects effects) {
        this.plugin = plugin;
        this.coordinator = coordinator;
        this.effects = effects;
    }

    ScheduledTask schedule(World world, long targetTime, int speed, Runnable onComplete) {

        final long startTime = world.getTime();
        final long totalDistance = SleepMath.distanceTo(startTime, targetTime);

        if (totalDistance <= 0) {
            SchedulerAdapter.executeGlobal(plugin, () -> {
                world.setTime(targetTime);
                if (onComplete != null) onComplete.run();
            });
            return null;
        }

        final int totalSteps = SleepMath.gradualSteps(totalDistance, speed);
        totalStepsByWorld.put(world, totalSteps);

        final ScheduledTask[] taskHolder = new ScheduledTask[1];

        final long[] covered = {0};

        taskHolder[0] = SchedulerAdapter.runGlobalTaskTimer(plugin, () -> {

            long now = world.getTime() % SleepMath.DAY_LENGTH;
            long remaining = SleepMath.distanceTo(now, targetTime);

            if (covered[0] >= totalDistance) {
                world.setTime(targetTime);
                effects.clearPhantoms(world);
                totalStepsByWorld.remove(world);
                if (taskHolder[0] != null) {
                    taskHolder[0].cancel();
                }
                if (onComplete != null) {
                    onComplete.run();
                }
                return;
            }
            if (coordinator.getSleepingCount(world) < coordinator.getRequiredSleepingCount(world)
                    && !coordinator.isSkipCompleting(world, targetTime)) {
                totalStepsByWorld.remove(world);
                coordinator.cancelSkip(world);
                if (taskHolder[0] != null) taskHolder[0].cancel();
                return;
            }

            long step = Math.min(speed, remaining);
            world.setTime((now + step) % SleepMath.DAY_LENGTH);
            covered[0] += step;

            coordinator.updateSleepStatus(world);

            if (totalDistance > 0) {
                effects.setBossBarProgress(world, (double) covered[0] / totalDistance);
            }
        }, 1L, 1L);

        return taskHolder[0];
    }

    void discard(World world) {
        totalStepsByWorld.remove(world);
    }

    int totalSteps(World world) {
        Integer steps = totalStepsByWorld.get(world);
        return steps != null ? steps : -1;
    }

    void clear() {
        totalStepsByWorld.clear();
    }
}
