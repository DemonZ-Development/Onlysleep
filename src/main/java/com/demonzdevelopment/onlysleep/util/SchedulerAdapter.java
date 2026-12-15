package com.demonzdevelopment.onlysleep.util;

import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.plugin.IllegalPluginAccessException;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitTask;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;
import java.util.function.Supplier;

public final class SchedulerAdapter {

    private static final ScheduledTask NOOP_TASK = new ScheduledTask() {
        @Override
        public void cancel() {}

        @Override
        public boolean isCancelled() {
            return true;
        }
    };

    private SchedulerAdapter() {}

    private static boolean isPluginEnabled(JavaPlugin plugin) {
        return plugin != null && plugin.isEnabled();
    }

    private static boolean isIllegalPluginAccess(Throwable error) {
        return error instanceof IllegalPluginAccessException
            || (error instanceof InvocationTargetException && error.getCause() instanceof IllegalPluginAccessException);
    }

    private static ScheduledTask scheduleBukkitTask(Supplier<BukkitTask> taskSupplier) {
        try {
            return new BukkitScheduledTask(taskSupplier.get());
        } catch (IllegalPluginAccessException e) {
            return NOOP_TASK;
        }
    }

    public static boolean isGlobalTickThread() {
        try {
            Method m = Bukkit.class.getMethod("isGlobalTickThread");
            return (boolean) m.invoke(null);
        } catch (ReflectiveOperationException e) {
            return false;
        }
    }

    public static boolean isOwnedByCurrentRegion(Entity entity) {
        if (entity == null) {
            return false;
        }
        try {
            Method m = Bukkit.class.getMethod("isOwnedByCurrentRegion", Entity.class);
            return (boolean) m.invoke(null, entity);
        } catch (ReflectiveOperationException e) {
            return false;
        }
    }

    public static ScheduledTask runTaskLater(JavaPlugin plugin, World world, Runnable task, long delay) {
        if (PlatformAdapter.isFolia()) {
            return world != null
                ? runFoliaTask(plugin, world, task, delay, 0)
                : runFoliaGlobalTask(plugin, task, delay, 0);
        }
        return scheduleBukkitTask(() -> delay <= 0
            ? Bukkit.getScheduler().runTask(plugin, task)
            : Bukkit.getScheduler().runTaskLater(plugin, task, delay));
    }

    public static ScheduledTask runTaskTimer(JavaPlugin plugin, World world, Runnable task, long delay, long period) {
        if (PlatformAdapter.isFolia()) {
            return world != null
                ? runFoliaTask(plugin, world, task, delay, period)
                : runFoliaGlobalTask(plugin, task, delay, period);
        }
        return scheduleBukkitTask(() -> (delay <= 0 && period <= 0)
            ? Bukkit.getScheduler().runTask(plugin, task)
            : Bukkit.getScheduler().runTaskTimer(plugin, task, delay, period));
    }

    public static ScheduledTask runGlobalTask(JavaPlugin plugin, Runnable task) {
        if (PlatformAdapter.isFolia()) {
            return runFoliaGlobalTask(plugin, task, 0, 0);
        }
        return scheduleBukkitTask(() -> Bukkit.getScheduler().runTask(plugin, task));
    }

    public static ScheduledTask runGlobalTaskLater(JavaPlugin plugin, Runnable task, long delay) {
        if (PlatformAdapter.isFolia()) {
            return runFoliaGlobalTask(plugin, task, delay, 0);
        }
        return scheduleBukkitTask(() -> delay <= 0
            ? Bukkit.getScheduler().runTask(plugin, task)
            : Bukkit.getScheduler().runTaskLater(plugin, task, delay));
    }

    public static ScheduledTask runGlobalTaskTimer(JavaPlugin plugin, Runnable task, long delay, long period) {
        if (PlatformAdapter.isFolia()) {
            return runFoliaGlobalTask(plugin, task, delay, period);
        }
        return scheduleBukkitTask(() -> (delay <= 0 && period <= 0)
            ? Bukkit.getScheduler().runTask(plugin, task)
            : Bukkit.getScheduler().runTaskTimer(plugin, task, delay, period));
    }

    public static void executeGlobal(JavaPlugin plugin, Runnable task) {
        if (!PlatformAdapter.isFolia() || isGlobalTickThread() || !isPluginEnabled(plugin)) {
            task.run();
            return;
        }
        runGlobalTask(plugin, task);
    }

    public static void runPlayerTask(JavaPlugin plugin, Player player, Runnable task) {
        runEntityTask(plugin, player, task);
    }

    public static void runEntityTask(JavaPlugin plugin, Entity entity, Runnable task) {
        if (entity == null) {
            return;
        }
        if (!PlatformAdapter.isFolia()) {
            scheduleBukkitTask(() -> Bukkit.getScheduler().runTask(plugin, task));
            return;
        }
        try {
            Object scheduler = entity.getClass().getMethod("getScheduler").invoke(entity);
            Method run = scheduler.getClass().getMethod("run", Plugin.class, Consumer.class, Runnable.class);
            run.setAccessible(true);
            run.invoke(scheduler, plugin, (Consumer<Object>) ignored -> task.run(), (Runnable) () -> {});
        } catch (IllegalPluginAccessException e) {
            return;
        } catch (ReflectiveOperationException e) {
            if (isIllegalPluginAccess(e)) {
                return;
            }
            throw new IllegalStateException("Failed to schedule Folia entity task", e);
        }
    }

    public static void executeEntity(JavaPlugin plugin, Entity entity, Runnable task) {
        if (entity == null) {
            return;
        }
        if (!PlatformAdapter.isFolia() || isOwnedByCurrentRegion(entity) || !isPluginEnabled(plugin)) {
            task.run();
            return;
        }
        runEntityTask(plugin, entity, task);
    }

    public static void runCommandReply(JavaPlugin plugin, CommandSender sender, Runnable task) {
        if (PlatformAdapter.isFolia() && sender instanceof Player player) {
            runPlayerTask(plugin, player, task);
            return;
        }
        runGlobalTask(plugin, task);
    }

    private static ScheduledTask runFoliaTask(JavaPlugin plugin, World world, Runnable task, long delay, long period) {
        try {
            Object regionScheduler = Bukkit.class.getMethod("getRegionScheduler").invoke(null);
            org.bukkit.Location spawn = world.getSpawnLocation();
            int chunkX = spawn.getBlockX() >> 4;
            int chunkZ = spawn.getBlockZ() >> 4;
            return scheduleOnFoliaScheduler(
                regionScheduler,
                new Class<?>[]{Plugin.class, World.class, int.class, int.class},
                new Object[]{plugin, world, chunkX, chunkZ},
                task,
                delay,
                period
            );
        } catch (IllegalPluginAccessException e) {
            return NOOP_TASK;
        } catch (ReflectiveOperationException e) {
            if (isIllegalPluginAccess(e)) {
                return NOOP_TASK;
            }
            throw new IllegalStateException("Failed to schedule Folia region task", e);
        }
    }

    private static ScheduledTask runFoliaGlobalTask(JavaPlugin plugin, Runnable task, long delay, long period) {
        try {
            Object globalRegionScheduler = Bukkit.class.getMethod("getGlobalRegionScheduler").invoke(null);
            return scheduleOnFoliaScheduler(
                globalRegionScheduler,
                new Class<?>[]{Plugin.class},
                new Object[]{plugin},
                task,
                delay,
                period
            );
        } catch (IllegalPluginAccessException e) {
            return NOOP_TASK;
        } catch (ReflectiveOperationException e) {
            if (isIllegalPluginAccess(e)) {
                return NOOP_TASK;
            }
            throw new IllegalStateException("Failed to schedule Folia global region task", e);
        }
    }

    private static ScheduledTask scheduleOnFoliaScheduler(
        Object scheduler,
        Class<?>[] prefixTypes,
        Object[] prefixArgs,
        Runnable task,
        long delay,
        long period
    ) throws ReflectiveOperationException {
        AtomicReference<Object> taskRef = new AtomicReference<>();
        Consumer<Object> consumer = scheduledTask -> {
            if (scheduledTask != null) {
                taskRef.compareAndSet(null, scheduledTask);
            }
            task.run();
        };

        String methodName;
        Class<?>[] suffixTypes;
        Object[] suffixArgs;
        if (period > 0) {
            methodName = "runAtFixedRate";
            suffixTypes = new Class<?>[]{Consumer.class, long.class, long.class};
            suffixArgs = new Object[]{consumer, Math.max(1L, delay), period};
        } else if (delay > 0) {
            methodName = "runDelayed";
            suffixTypes = new Class<?>[]{Consumer.class, long.class};
            suffixArgs = new Object[]{consumer, delay};
        } else {
            methodName = "run";
            suffixTypes = new Class<?>[]{Consumer.class};
            suffixArgs = new Object[]{consumer};
        }

        Class<?>[] fullTypes = new Class<?>[prefixTypes.length + suffixTypes.length];
        System.arraycopy(prefixTypes, 0, fullTypes, 0, prefixTypes.length);
        System.arraycopy(suffixTypes, 0, fullTypes, prefixTypes.length, suffixTypes.length);

        Object[] fullArgs = new Object[prefixArgs.length + suffixArgs.length];
        System.arraycopy(prefixArgs, 0, fullArgs, 0, prefixArgs.length);
        System.arraycopy(suffixArgs, 0, fullArgs, prefixArgs.length, suffixArgs.length);

        Method method = scheduler.getClass().getMethod(methodName, fullTypes);
        method.setAccessible(true);
        Object scheduledTask = method.invoke(scheduler, fullArgs);
        if (scheduledTask != null) {
            taskRef.compareAndSet(null, scheduledTask);
        }
        return new FoliaScheduledTask(taskRef);
    }

    public interface ScheduledTask {
        void cancel();
        boolean isCancelled();
    }

    private static class BukkitScheduledTask implements ScheduledTask {
        private final BukkitTask task;

        BukkitScheduledTask(BukkitTask task) {
            this.task = task;
        }

        @Override
        public void cancel() {
            task.cancel();
        }

        @Override
        public boolean isCancelled() {
            return task.isCancelled();
        }
    }

    private static class FoliaScheduledTask implements ScheduledTask {
        private final AtomicReference<Object> taskRef;
        private volatile boolean cancelled = false;

        FoliaScheduledTask(AtomicReference<Object> taskRef) {
            this.taskRef = taskRef;
        }

        @Override
        public void cancel() {
            this.cancelled = true;
            Object taskObject = taskRef.get();
            if (taskObject == null) return;
            try {
                Method cancel = taskObject.getClass().getMethod("cancel");
                cancel.setAccessible(true);
                cancel.invoke(taskObject);
            } catch (Exception ignored) {
            }
        }

        @Override
        public boolean isCancelled() {
            Object taskObject = taskRef.get();
            if (taskObject != null) {
                try {
                    Method isCancelled = taskObject.getClass().getMethod("isCancelled");
                    isCancelled.setAccessible(true);
                    return (boolean) isCancelled.invoke(taskObject);
                } catch (Exception ignored) {
                }
            }
            return cancelled;
        }
    }
}
