package com.demonzdevelopment.onlysleep.manager;

import com.demonzdevelopment.onlysleep.Onlysleep;
import com.demonzdevelopment.onlysleep.common.SleepMath;
import com.demonzdevelopment.onlysleep.config.ConfigManager;
import com.demonzdevelopment.onlysleep.util.SchedulerAdapter;
import com.demonzdevelopment.onlysleep.util.SchedulerAdapter.ScheduledTask;
import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.entity.Player;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

final class SkipCoordinator {

    private static final long DAWN_COMPLETE_WINDOW_TICKS = 1500;

    private final Onlysleep plugin;
    private final ConfigManager configManager;
    private final SleepCounts counts;
    private final SleepEffects effects;
    private final GradualSkipController gradualSkip;
    private final Map<World, Set<UUID>> sleepingPlayers;

    private final Map<World, ScheduledTask> skipTasks = new ConcurrentHashMap<>();
    private final Map<World, ScheduledTask> bossBarTasks = new ConcurrentHashMap<>();
    private final Set<World> activeTransitions = ConcurrentHashMap.newKeySet();
    private final Map<World, String> skippingPlayerNames = new ConcurrentHashMap<>();
    private final Map<World, Long> lastSkipCompletedAt = new ConcurrentHashMap<>();

    SkipCoordinator(Onlysleep plugin, ConfigManager configManager, SleepCounts counts,
                    SleepEffects effects, Map<World, Set<UUID>> sleepingPlayers) {
        this.plugin = plugin;
        this.configManager = configManager;
        this.counts = counts;
        this.effects = effects;
        this.sleepingPlayers = sleepingPlayers;
        this.gradualSkip = new GradualSkipController(plugin, this, effects);
    }

    boolean isSkipScheduled(World world) {
        return skipTasks.containsKey(world);
    }

    boolean isSkipActive(World world) {
        return activeTransitions.contains(world) || skipTasks.containsKey(world);
    }

    boolean isSkipCompleting(World world) {
        return isSkipCompleting(world, skipTargetTime());
    }

    boolean isSkipCompleting(World world, long targetTime) {
        if (isMorningArrived(world)) return true;
        long now = world.getTime() % SleepMath.DAY_LENGTH;
        long remaining = SleepMath.distanceTo(now, targetTime);
        return remaining <= DAWN_COMPLETE_WINDOW_TICKS;
    }

    private static boolean isMorningArrived(World world) {
        return !SleepManager.isNight(world.getTime()) && !world.hasStorm() && !world.isThundering();
    }

    private long skipTargetTime() {
        return configManager.isResetTime() ? 0 : configManager.getMorningTime();
    }

    void checkSleepStatus(World world) {
        if (skipTasks.containsKey(world)) return;

        int required = getRequiredSleepingCount(world);
        int current = getSleepingCount(world);

        if (current >= required && required > 0) {
            scheduleSkip(world);
        }
    }

    private void scheduleSkip(World world) {
        int delay = configManager.getSkipDelayTicks();

        String playerName = getSleepingPlayerName(world);
        skippingPlayerNames.put(world, playerName);
        if (configManager.isShowBossBar()) {
            effects.showBossBar(world, playerName);
        }
        if (configManager.isShowBossBar() || configManager.isShowActionBar()) {
            ScheduledTask uiTask = SchedulerAdapter.runGlobalTaskTimer(plugin, () -> {
                if (!skipTasks.containsKey(world)) {
                    removeBossBar(world);
                    return;
                }
                updateSleepStatus(world);
            }, 0L, 10L);
            bossBarTasks.put(world, uiTask);
        }

        ScheduledTask task = SchedulerAdapter.runGlobalTaskLater(plugin, () -> skipNight(world), delay);

        skipTasks.put(world, task);
    }

    void cancelSkip(World world) {
        activeTransitions.remove(world);
        gradualSkip.discard(world);
        ScheduledTask task = skipTasks.remove(world);
        if (task != null) {
            task.cancel();
        }
        skippingPlayerNames.remove(world);
        removeBossBar(world);
    }

    void forceSkipNight(World world) {
        if (world == null) throw new IllegalArgumentException("world cannot be null");
        cancelSkip(world);
        SchedulerAdapter.executeGlobal(plugin, () -> {
            cancelSkip(world);
            skipNight(world);
        });
    }

    void skipNight(World world) {
        SchedulerAdapter.executeGlobal(plugin, () -> performSkipNight(world));
    }

    private void performSkipNight(World world) {
        try {
            Player initiator = null;
            Set<UUID> sleeping = sleepingPlayers.get(world);
            if (sleeping != null && !sleeping.isEmpty()) {
                initiator = Bukkit.getPlayer(sleeping.iterator().next());
            }
            com.demonzdevelopment.onlysleep.api.events.NightSkipEvent skipEvent = new com.demonzdevelopment.onlysleep.api.events.NightSkipEvent(world, initiator, getSleepingCount(world), getRequiredSleepingCount(world), getTotalPlayerCount(world));
            Bukkit.getPluginManager().callEvent(skipEvent);
            if (skipEvent.isCancelled()) {
                cancelSkip(world);
                return;
            }
        } catch (Exception ignored) {}

        boolean clearedRain = false;
        if (configManager.isClearWeather() && world.hasStorm()) {
            if (configManager.isResetWeather()) {
                world.setStorm(false);
                clearedRain = true;
                if (configManager.isResetWeatherCycle()) {
                    world.setWeatherDuration(Integer.MAX_VALUE);
                }
            }
        }

        boolean clearedThunder = false;
        if (configManager.isClearThunder() && world.isThundering()) {
            if (configManager.isResetThunder()) {
                world.setThundering(false);
                clearedThunder = true;
                if (configManager.isResetWeatherCycle()) {
                    world.setThunderDuration(Integer.MAX_VALUE);
                }
            }
        }

        final boolean weatherWasCleared = clearedRain || clearedThunder;

        final String playerName = getSleepingPlayerName(world);
        skippingPlayerNames.put(world, playerName);

        Runnable onSkipComplete = () -> {

            activeTransitions.remove(world);

            if (configManager.isPlaySounds()) {
                if (weatherWasCleared) {
                    effects.playSound(world, configManager.getStormSound(),
                        configManager.getStormSoundVolume(), configManager.getStormSoundPitch());
                }
                effects.playSkipSound(world);
            }

            if (configManager.isShowTitle()) {
                effects.showSkipTitle(world, playerName);
            }

            effects.broadcastSkipMessages(world, playerName, weatherWasCleared);

            sleepingPlayers.remove(world);
            skipTasks.remove(world);
            removeBossBar(world);
            if (configManager.getSkipCooldownSeconds() > 0) {
                lastSkipCompletedAt.put(world, System.currentTimeMillis());
            }
        };

        String skipType = configManager.getSkipType();
        long targetTime = configManager.isResetTime() ? 0 : configManager.getMorningTime();

        switch (skipType.toLowerCase(Locale.ROOT)) {
            case "gradual":
                activeTransitions.add(world);
                ScheduledTask gradualTask = gradualSkip.schedule(world, targetTime,
                        configManager.getGradualSkipSpeedTicks(), onSkipComplete);
                if (gradualTask != null) {
                    skipTasks.put(world, gradualTask);
                }
                break;
            case "speed":
                activeTransitions.add(world);
                ScheduledTask speedTask = gradualSkip.schedule(world, targetTime, 150, onSkipComplete);
                if (speedTask != null) {
                    skipTasks.put(world, speedTask);
                }
                break;
            case "instant":
            default:
                world.setTime(targetTime);
                onSkipComplete.run();
                break;
        }
    }

    void updateSleepStatus(World world) {
        if (!skipTasks.containsKey(world)) return;

        int total = getRequiredSleepingCount(world);
        int current = getSleepingCount(world);

        effects.updateBossBar(world, current, total, skippingPlayerNames.getOrDefault(world, "Players"));
        effects.updateActionBar(world, current, total, this::isSleeper);
    }

    private boolean isSleeper(Player player) {
        if (player == null) return false;
        World world = player.getWorld();
        UUID id = player.getUniqueId();
        if (world == null || id == null) return false;
        Set<UUID> players = sleepingPlayers.get(world);
        return players != null && players.contains(id);
    }

    String skippingPlayerName(World world) {
        return skippingPlayerNames.get(world);
    }

    ScheduledTask scheduleGradualSkip(World world, long targetTime, int speed, Runnable onComplete) {
        return gradualSkip.schedule(world, targetTime, speed, onComplete);
    }

    int gradualSkipTotalSteps(World world) {
        return gradualSkip.totalSteps(world);
    }

    int getSleepingCount(World world) {
        return counts.getSleepingCount(world);
    }

    int getRequiredSleepingCount(World world) {
        return counts.getRequiredSleepingCount(world);
    }

    int getTotalPlayerCount(World world) {
        return counts.getTotalPlayerCount(world);
    }

    private String getSleepingPlayerName(World world) {
        Set<UUID> players = sleepingPlayers.get(world);
        if (players != null && !players.isEmpty()) {
            Player p = Bukkit.getPlayer(players.iterator().next());
            if (p != null) return SleepEffects.displayName(p);
        }
        return "Unknown";
    }

    private void removeBossBar(World world) {
        effects.removeBossBar(world);

        ScheduledTask task = bossBarTasks.remove(world);
        if (task != null) task.cancel();
    }

    int getRemainingCooldownSeconds(World world) {
        int cooldown = configManager.getSkipCooldownSeconds();
        if (cooldown <= 0) {
            return 0;
        }
        Long completedAt = lastSkipCompletedAt.get(world);
        if (completedAt == null) {
            return 0;
        }
        long remainingMs = (cooldown * 1000L) - (System.currentTimeMillis() - completedAt);
        if (remainingMs <= 0) {
            lastSkipCompletedAt.remove(world, completedAt);
            return 0;
        }
        return (int) Math.ceil(remainingMs / 1000.0);
    }

    void clearCooldown(World world) {
        lastSkipCompletedAt.remove(world);
    }

    void shutdown() {
        skipTasks.values().forEach(ScheduledTask::cancel);
        skipTasks.clear();

        bossBarTasks.values().forEach(ScheduledTask::cancel);
        bossBarTasks.clear();

        activeTransitions.clear();
        skippingPlayerNames.clear();
        lastSkipCompletedAt.clear();
        gradualSkip.clear();
    }
}
