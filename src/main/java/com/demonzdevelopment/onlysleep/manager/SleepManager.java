package com.demonzdevelopment.onlysleep.manager;

import com.demonzdevelopment.onlysleep.Onlysleep;
import com.demonzdevelopment.onlysleep.config.ConfigManager;
import com.demonzdevelopment.onlysleep.util.SchedulerAdapter;
import com.demonzdevelopment.onlysleep.util.SchedulerAdapter.ScheduledTask;
import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.entity.Player;

import java.util.Collections;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class SleepManager {

    public static final long NIGHT_START_TICK = 12542;

    public static final long NIGHT_END_TICK = 23458;

    public static boolean isNight(long time) {
        return time >= NIGHT_START_TICK && time <= NIGHT_END_TICK;
    }

    private static final long DAWN_COMPLETE_WINDOW_TICKS = 1500;

    private final Onlysleep plugin;
    private final ConfigManager configManager;
    private final SleepGamerules gamerules;
    private final SleepCounts counts;
    private final SleepEffects effects;
    private final GradualSkipController gradualSkip;

    private final Map<World, Set<UUID>> sleepingPlayers = new ConcurrentHashMap<>();
    private final Map<World, ScheduledTask> skipTasks = new ConcurrentHashMap<>();
    private final Map<World, ScheduledTask> bossBarTasks = new ConcurrentHashMap<>();
    private final Set<World> activeTransitions = ConcurrentHashMap.newKeySet();
    private final Map<World, String> skippingPlayerNames = new ConcurrentHashMap<>();

    public SleepManager(Onlysleep plugin, ConfigManager configManager) {
        this(plugin, configManager, new SleepGamerules.BukkitGameruleAccess());
    }

    SleepManager(Onlysleep plugin, ConfigManager configManager, SleepGamerules.GameruleAccess gameruleAccess) {
        this.plugin = plugin;
        this.configManager = configManager;
        this.gamerules = new SleepGamerules(configManager, gameruleAccess);
        this.counts = new SleepCounts(configManager, sleepingPlayers);
        this.effects = new SleepEffects(plugin, configManager);
        this.gradualSkip = new GradualSkipController(plugin, this, effects);
    }

    public void applyGamerules() {
        gamerules.applyAll();
    }

    public void applyGamerule(World world) {
        gamerules.apply(world);
    }

    public void restoreGamerules() {
        gamerules.restoreAll();
    }

    public void onPlayerBedEnter(Player player) {
        World world = player.getWorld();

        if (!configManager.isWorldEnabled(world.getName())) return;

        sleepingPlayers.computeIfAbsent(world, k -> ConcurrentHashMap.newKeySet()).add(player.getUniqueId());


        try {
            int cur = getSleepingCount(world);
            int req = getRequiredSleepingCount(world);
            com.demonzdevelopment.onlysleep.api.events.SleepStartEvent startEvent = new com.demonzdevelopment.onlysleep.api.events.SleepStartEvent(player, cur, req);
            Bukkit.getPluginManager().callEvent(startEvent);
            if (startEvent.isCancelled()) {
                Set<UUID> set = sleepingPlayers.get(world);
                if (set != null) {
                    set.remove(player.getUniqueId());
                    if (set.isEmpty()) sleepingPlayers.remove(world);
                }
                return;
            }
        } catch (Exception ignored) {}

        Map<String, String> placeholders = new HashMap<>();
        placeholders.put("player", SleepEffects.displayName(player));
        placeholders.put("count", String.valueOf(getSleepingCount(world)));
        placeholders.put("required", String.valueOf(getRequiredSleepingCount(world)));

        String message = configManager.getMessage("sleep.start-sleep", placeholders);
        for (Player p : world.getPlayers()) {
            p.sendMessage(message);
        }

        if (configManager.isPlaySounds()) {
            effects.playSound(world, configManager.getNightSound(),
                configManager.getNightSoundVolume(), configManager.getNightSoundPitch());
        }

        checkSleepStatus(world);
    }

    private static boolean isMorningArrived(World world) {
        return !isNight(world.getTime()) && !world.hasStorm() && !world.isThundering();
    }

    private long skipTargetTime() {
        return configManager.isResetTime() ? 0 : configManager.getMorningTime();
    }

    boolean isSkipCompleting(World world, long targetTime) {
        if (isMorningArrived(world)) return true;
        long now = world.getTime() % 24000;
        long remaining = targetTime <= now ? (24000 - now) + targetTime : targetTime - now;
        return remaining <= DAWN_COMPLETE_WINDOW_TICKS;
    }

    public void onPlayerBedLeave(Player player) {
        depart(player, com.demonzdevelopment.onlysleep.api.events.SleepCancelEvent.Cause.BED_LEAVE, true);
    }

    public void onPlayerQuit(Player player) {
        World world = player.getWorld();
        boolean skipActive = activeTransitions.contains(world) || skipTasks.containsKey(world);

        depart(player, com.demonzdevelopment.onlysleep.api.events.SleepCancelEvent.Cause.QUIT, false);

        if (!skipActive) {
            checkSleepStatus(world);
        }
    }

    private void depart(Player player, com.demonzdevelopment.onlysleep.api.events.SleepCancelEvent.Cause cause, boolean announce) {
        World world = player.getWorld();

        Set<UUID> players = sleepingPlayers.get(world);
        if (players != null) {
            players.remove(player.getUniqueId());
            if (players.isEmpty()) {
                sleepingPlayers.remove(world);
            }
        }

        if ((activeTransitions.contains(world) || skipTasks.containsKey(world)) && isSkipCompleting(world, skipTargetTime())) {
            return;
        }

        if (!skipTasks.containsKey(world)) return;

        int required = getRequiredSleepingCount(world);
        int current = getSleepingCount(world);
        if (current >= required) return;

        if (announce) {
            Map<String, String> placeholders = new HashMap<>();
            placeholders.put("player", SleepEffects.displayName(player));
            String message = configManager.getMessage("sleep.cancelled", placeholders);
            for (Player p : world.getPlayers()) {
                p.sendMessage(message);
            }
        }

        try {
            com.demonzdevelopment.onlysleep.api.events.SleepCancelEvent cancelEvent = new com.demonzdevelopment.onlysleep.api.events.SleepCancelEvent(player, cause, current, required);
            Bukkit.getPluginManager().callEvent(cancelEvent);
        } catch (Exception ignored) {}

        cancelSkip(world);
    }

    public boolean isSkipScheduled(World world) {
        return skipTasks.containsKey(world);
    }

    public boolean isPlayerSleeping(Player player) {
        Set<UUID> players = sleepingPlayers.get(player.getWorld());
        return players != null && players.contains(player.getUniqueId());
    }

    private void checkSleepStatus(World world) {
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
            ScheduledTask uiTask = SchedulerAdapter.runTaskTimer(plugin, world, () -> {
                if (!skipTasks.containsKey(world)) {
                    removeBossBar(world);
                    return;
                }
                updateSleepStatus(world);
            }, 0L, 10L);
            bossBarTasks.put(world, uiTask);
        }

        ScheduledTask task = SchedulerAdapter.runTaskLater(plugin, world, () -> {
            skipNight(world);
        }, delay);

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

    private void skipNight(World world) {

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

            SchedulerAdapter.runGlobalTask(plugin, () ->
                effects.broadcastSkipMessages(world, playerName, weatherWasCleared)
            );

            sleepingPlayers.remove(world);
            skipTasks.remove(world);
            removeBossBar(world);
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

    public void updateSleepStatus(World world) {
        if (!skipTasks.containsKey(world)) return;

        int total = getRequiredSleepingCount(world);
        int current = getSleepingCount(world);

        effects.updateBossBar(world, current, total, skippingPlayerNames.getOrDefault(world, "Players"));
        effects.updateActionBar(world, current, total, this::isPlayerSleeping);
    }

    public Set<UUID> getSleepingPlayers(World world) {
        Set<UUID> players = sleepingPlayers.get(world);
        return players == null ? null : Collections.unmodifiableSet(players);
    }

    private String getSleepingPlayerName(World world) {
        Set<UUID> players = sleepingPlayers.get(world);
        if (players != null && !players.isEmpty()) {
            Player p = Bukkit.getPlayer(players.iterator().next());
            if (p != null) return SleepEffects.displayName(p);
        }
        return "Unknown";
    }

    public int getRequiredSleepingCount(World world) {
        return counts.getRequiredSleepingCount(world);
    }

    public int getSleepingCount(World world) {
        return counts.getSleepingCount(world);
    }

    public int getTotalPlayerCount(World world) {
        return counts.getTotalPlayerCount(world);
    }

    private void removeBossBar(World world) {
        effects.removeBossBar(world);

        ScheduledTask task = bossBarTasks.remove(world);
        if (task != null) task.cancel();
    }

    public void shutdown() {

        skipTasks.values().forEach(ScheduledTask::cancel);
        skipTasks.clear();

        bossBarTasks.values().forEach(ScheduledTask::cancel);
        bossBarTasks.clear();

        effects.shutdown();

        sleepingPlayers.clear();
        activeTransitions.clear();
        gradualSkip.clear();
        skippingPlayerNames.clear();
    }

    public void cleanupWorld(World world) {
        gamerules.restore(world);
        cancelSkip(world);
        skippingPlayerNames.remove(world);
        sleepingPlayers.remove(world);
        removeBossBar(world);
    }

    private void clearPhantoms(World world) {
        effects.clearPhantoms(world);
    }

    public void forceSkipNight(World world) {
        if (world == null) throw new IllegalArgumentException("world cannot be null");
        skipNight(world);
    }

    void skipNightForTest(World world) {
        skipNight(world);
    }

    String getSkippingPlayerNameForTest(World world) {
        return skippingPlayerNames.get(world);
    }

    void clearPhantomsForTest(World world) {
        clearPhantoms(world);
    }

    ScheduledTask scheduleGradualSkipForTest(World world, long targetTime, int speed, Runnable onComplete) {
        return gradualSkip.schedule(world, targetTime, speed, onComplete);
    }

    int getGradualSkipTotalStepsForTest(World world) {
        return gradualSkip.totalSteps(world);
    }
}
