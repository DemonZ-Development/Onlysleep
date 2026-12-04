package com.demonzdevelopment.onlysleep.fabric;

import com.demonzdevelopment.onlysleep.fabric.api.events.NightSkipEvent;
import com.demonzdevelopment.onlysleep.fabric.config.FabricConfigManager;
import com.demonzdevelopment.onlysleep.fabric.scheduler.TaskScheduler;
import com.demonzdevelopment.onlysleep.fabric.time.LevelTime;
import com.demonzdevelopment.onlysleep.fabric.util.NightMath;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.saveddata.WeatherData;

import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

final class SkipCoordinator {

    private static final long DAWN_COMPLETE_WINDOW_TICKS = 1500;

    private final OnlysleepMod mod;
    private final FabricConfigManager config;
    private final TaskScheduler scheduler;
    private final LevelTime time;
    private final SleepCounts counts;
    private final SleepEffects effects;
    private final GradualSkipController gradualSkip;
    private final Map<ServerLevel, Set<UUID>> sleepingPlayers;

    private final Map<ServerLevel, TaskScheduler.Task> skipTasks = new ConcurrentHashMap<>();
    private final Map<ServerLevel, TaskScheduler.Task> worldBossBarTasks = new ConcurrentHashMap<>();
    private final Set<ServerLevel> activeTransitions = ConcurrentHashMap.newKeySet();
    private final Map<ServerLevel, String> skippingPlayerNames = new ConcurrentHashMap<>();
    private final Map<ServerLevel, Long> lastSkipCompletedAt = new ConcurrentHashMap<>();

    SkipCoordinator(OnlysleepMod mod, FabricConfigManager config, TaskScheduler scheduler, LevelTime time,
                    SleepCounts counts, SleepEffects effects, Map<ServerLevel, Set<UUID>> sleepingPlayers) {
        this.mod = mod;
        this.config = config;
        this.scheduler = scheduler;
        this.time = time;
        this.counts = counts;
        this.effects = effects;
        this.sleepingPlayers = sleepingPlayers;
        this.gradualSkip = new GradualSkipController(scheduler, this, effects, time);
    }

    boolean isSkipScheduled(ServerLevel level) {
        return skipTasks.containsKey(level);
    }

    boolean isSkipActive(ServerLevel level) {
        return activeTransitions.contains(level) || skipTasks.containsKey(level);
    }

    boolean isSkipCompleting(ServerLevel level) {
        return isSkipCompleting(level, skipTargetTime());
    }

    boolean isSkipCompleting(ServerLevel level, long targetTime) {
        if (isMorningArrived(level)) return true;
        return NightMath.distanceTo(time.dayTimeOf(level), targetTime) <= DAWN_COMPLETE_WINDOW_TICKS;
    }

    private boolean isMorningArrived(ServerLevel level) {
        return !NightMath.isNight(time.dayTimeOf(level)) && !level.isRaining() && !level.isThundering();
    }

    private long skipTargetTime() {
        return config.isResetTime() ? 0 : config.getMorningTime();
    }

    void checkSleepStatus(ServerLevel level) {
        if (skipTasks.containsKey(level)) return;

        int required = getRequiredSleepingCount(level);
        int current = getSleepingCount(level);

        if (current >= required && required > 0) {
            scheduleSkip(level);
        }
    }

    private void scheduleSkip(ServerLevel level) {
        String playerName = getSleepingPlayerName(level);
        skippingPlayerNames.put(level, playerName);
        if (config.isShowBossBar()) {
            effects.showBossBar(level, playerName);
        }
        if (config.isShowBossBar() || config.isShowActionBar()) {
            TaskScheduler.Task uiTask = scheduler.runTimer(1L, 10L, () -> {
                if (!skipTasks.containsKey(level)) {
                    removeBossBar(level);
                    return;
                }
                updateSleepStatus(level);
            });
            worldBossBarTasks.put(level, uiTask);
        }

        TaskScheduler.Task task = scheduler.runLater(config.getSkipDelayTicks(), () -> skipNight(level));
        skipTasks.put(level, task);
    }

    void cancelSkip(ServerLevel level) {
        activeTransitions.remove(level);
        TaskScheduler.Task task = skipTasks.remove(level);
        if (task != null) task.cancel();
        skippingPlayerNames.remove(level);
        removeBossBar(level);
    }

    void forceSkipNight(ServerLevel level) {
        if (level == null) throw new IllegalArgumentException("level cannot be null");
        cancelSkip(level);
        skipNight(level);
    }

    private void skipNight(ServerLevel level) {
        try {
            ServerPlayer initiator = null;
            var sleeping = sleepingPlayers.get(level);
            if (sleeping != null && !sleeping.isEmpty()) initiator = level.getServer().getPlayerList().getPlayer(sleeping.iterator().next());
            NightSkipEvent ev = new NightSkipEvent(
                level,
                initiator,
                getSleepingCount(level),
                getRequiredSleepingCount(level),
                getTotalPlayerCount(level)
            );
            NightSkipEvent.EVENT.invoker().onNightSkip(ev);
            if (ev.isCancelled()) { cancelSkip(level); return; }
        } catch (RuntimeException exception) {
            mod.logger().warn("NightSkipEvent listener failed", exception);
        }

        WeatherData weather = level.getServer().getWeatherData();

        boolean clearedRain = false;
        if (config.isClearWeather() && level.isRaining() && weather.isRaining()) {
            if (config.isResetWeather()) {
                weather.setRaining(false);
                clearedRain = true;
                if (config.isResetWeatherCycle()) {
                    weather.setRainTime(Integer.MAX_VALUE);
                }
            }
        }

        boolean clearedThunder = false;
        if (config.isClearThunder() && level.isThundering() && weather.isThundering()) {
            if (config.isResetThunder()) {
                weather.setThundering(false);
                clearedThunder = true;
                if (config.isResetWeatherCycle()) {
                    weather.setThunderTime(Integer.MAX_VALUE);
                }
            }
        }

        final boolean weatherWasCleared = clearedRain || clearedThunder;

        final String playerName = getSleepingPlayerName(level);
        skippingPlayerNames.put(level, playerName);

        Runnable onSkipComplete = () -> {
            activeTransitions.remove(level);

            if (config.isPlaySounds()) {
                if (weatherWasCleared) {
                    effects.playSound(level, config.getStormSound(),
                        config.getStormSoundVolume(), config.getStormSoundPitch());
                }
                effects.playSound(level, config.getSkipSound(),
                    config.getSkipSoundVolume(), config.getSkipSoundPitch());
            }

            if (config.isShowTitle()) {
                effects.showSkipTitle(level, playerName);
            }

            scheduler.runSync(() -> effects.broadcastSkipMessages(level, playerName, weatherWasCleared));

            sleepingPlayers.remove(level);
            skipTasks.remove(level);
            removeBossBar(level);
            if (config.getSkipCooldownSeconds() > 0) {
                lastSkipCompletedAt.put(level, System.currentTimeMillis());
            }
        };

        String skipType = config.getSkipType();
        long targetTime = config.isResetTime() ? 0 : config.getMorningTime();

        switch (skipType.toLowerCase(Locale.ROOT)) {
            case "gradual" -> {
                activeTransitions.add(level);
                TaskScheduler.Task gradualTask =
                    gradualSkip.schedule(level, targetTime, config.getGradualSkipSpeedTicks(), onSkipComplete);
                if (gradualTask != null) skipTasks.put(level, gradualTask);
            }
            case "speed" -> {
                activeTransitions.add(level);
                TaskScheduler.Task speedTask =
                    gradualSkip.schedule(level, targetTime, 150, onSkipComplete);
                if (speedTask != null) skipTasks.put(level, speedTask);
            }
            default -> {
                finishSkipInstant(level, targetTime);
                onSkipComplete.run();
            }
        }
    }

    void finishSkipInstant(ServerLevel level, long targetTime) {
        if (targetTime == 0) {
            time.wakeFromSleep(level);
        } else {
            time.setDayTime(level, targetTime);
        }
        wakeUpSleepers(level);
        effects.clearPhantoms(level);
    }

    private void wakeUpSleepers(ServerLevel level) {
        for (ServerPlayer p : level.players()) {
            if (p.isSleeping()) {
                p.stopSleeping();
            }
        }
    }

    void updateSleepStatus(ServerLevel level) {
        if (!skipTasks.containsKey(level)) return;

        int total = getRequiredSleepingCount(level);
        int current = getSleepingCount(level);

        effects.updateBossBar(level, current, total, skippingPlayerNames.getOrDefault(level, "Players"));
        effects.updateActionBar(level, current, total, this::isSleeper);
    }

    private boolean isSleeper(ServerPlayer player) {
        if (player == null) return false;
        ServerLevel level = player.level();
        UUID id = player.getUUID();
        if (level == null || id == null) return false;
        Set<UUID> players = sleepingPlayers.get(level);
        return players != null && players.contains(id);
    }

    int getSleepingCount(ServerLevel level) {
        return counts.getSleepingCount(level);
    }

    int getRequiredSleepingCount(ServerLevel level) {
        return counts.getRequiredSleepingCount(level);
    }

    int getTotalPlayerCount(ServerLevel level) {
        return counts.getTotalPlayerCount(level);
    }

    private String getSleepingPlayerName(ServerLevel level) {
        Set<UUID> players = sleepingPlayers.get(level);
        if (players != null && !players.isEmpty()) {
            ServerPlayer p = level.getServer().getPlayerList().getPlayer(players.iterator().next());
            if (p != null) return p.getName().getString();
        }
        return "Unknown";
    }

    private void removeBossBar(ServerLevel level) {
        effects.removeBossBar(level);

        TaskScheduler.Task task = worldBossBarTasks.remove(level);
        if (task != null) task.cancel();
    }

    int getRemainingCooldownSeconds(ServerLevel level) {
        int cooldown = config.getSkipCooldownSeconds();
        if (cooldown <= 0) {
            return 0;
        }
        Long completedAt = lastSkipCompletedAt.get(level);
        if (completedAt == null) {
            return 0;
        }
        long remainingMs = (cooldown * 1000L) - (System.currentTimeMillis() - completedAt);
        if (remainingMs <= 0) {
            lastSkipCompletedAt.remove(level, completedAt);
            return 0;
        }
        return (int) Math.ceil(remainingMs / 1000.0);
    }

    void clearCooldown(ServerLevel level) {
        lastSkipCompletedAt.remove(level);
    }

    void shutdown() {
        skipTasks.values().forEach(TaskScheduler.Task::cancel);
        skipTasks.clear();

        worldBossBarTasks.values().forEach(TaskScheduler.Task::cancel);
        worldBossBarTasks.clear();

        activeTransitions.clear();
        skippingPlayerNames.clear();
        lastSkipCompletedAt.clear();
    }
}
