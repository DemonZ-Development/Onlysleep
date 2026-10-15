package com.demonzdevelopment.onlysleep.manager;

import com.demonzdevelopment.onlysleep.Onlysleep;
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

        final long totalDistance;
        if (targetTime <= startTime) {

            totalDistance = (24000 - startTime) + targetTime;
        } else {

            totalDistance = targetTime - startTime;
        }

        if (totalDistance <= 0) {
            world.setTime(targetTime);
            if (onComplete != null) onComplete.run();
            return null;
        }

        final int totalSteps = (int) Math.ceil((double) totalDistance / speed);
        totalStepsByWorld.put(world, totalSteps);

        final ScheduledTask[] taskHolder = new ScheduledTask[1];

        final long[] covered = {0};

        taskHolder[0] = SchedulerAdapter.runTaskTimer(plugin, world, () -> {

            long now = world.getTime() % 24000;
            long remaining = targetTime <= now
                ? (24000 - now) + targetTime
                : targetTime - now;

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
            world.setTime((now + step) % 24000);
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
