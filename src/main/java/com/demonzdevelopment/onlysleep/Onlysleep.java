package com.demonzdevelopment.onlysleep;

import com.demonzdevelopment.onlysleep.config.ConfigManager;
import com.demonzdevelopment.onlysleep.listener.SleepListener;
import com.demonzdevelopment.onlysleep.manager.SleepManager;
import com.demonzdevelopment.onlysleep.command.OnlysleepCommand;
import com.demonzdevelopment.onlysleep.seasonal.HalloweenEasterEgg;
import com.demonzdevelopment.onlysleep.seasonal.WinterEasterEgg;
import com.demonzdevelopment.onlysleep.util.AfkTracker;
import com.demonzdevelopment.onlysleep.util.LegacyText;
import com.demonzdevelopment.onlysleep.util.OfflinePlayerTracker;
import com.demonzdevelopment.onlysleep.util.PlatformAdapter;
import com.demonzdevelopment.onlysleep.util.SchedulerAdapter;
import com.demonzdevelopment.onlysleep.util.SleepPlaceholderExpansion;
import com.demonzdevelopment.onlysleep.util.UpdateChecker;
import org.bstats.bukkit.Metrics;
import org.bstats.charts.SimplePie;
import org.bukkit.Bukkit;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.world.WorldLoadEvent;
import org.bukkit.event.world.WorldUnloadEvent;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class Onlysleep extends JavaPlugin {

    private static Onlysleep instance;
    private ConfigManager configManager;
    private SleepManager sleepManager;
    private UpdateChecker updateChecker;
    private SchedulerAdapter.ScheduledTask updateCheckerTask;
    private PlatformAdapter.ServerPlatform platform;
    private volatile HalloweenEasterEgg halloween;
    private volatile WinterEasterEgg winter;
    private volatile String cachedLatestVersion;
    private final Set<UUID> notifiedUpdatePlayers = ConcurrentHashMap.newKeySet();

    @Override
    public void onEnable() {
        instance = this;

        this.platform = PlatformAdapter.getPlatform();
        getLogger().info("Detected platform: " + platform.getDisplayName());

        this.configManager = new ConfigManager(this);
        configManager.loadConfigs();

        this.sleepManager = new SleepManager(this, configManager);

        getServer().getPluginManager().registerEvents(new SleepListener(sleepManager, configManager), this);

        registerWorldLifecycleListener();

        sleepManager.applyGamerules();

        OnlysleepCommand commandExecutor = new OnlysleepCommand(this, configManager);
        getCommand("onlysleep").setExecutor(commandExecutor);
        getCommand("onlysleep").setTabCompleter(commandExecutor);

        initializeMetrics();

        this.updateChecker = new UpdateChecker(this);
        if (configManager.isCheckForUpdates()) {
            checkForUpdates();

            this.updateCheckerTask = SchedulerAdapter.runGlobalTaskTimer(this, this::checkForUpdates, 288000L, 288000L);
        }

        registerPlaceholderExpansion();

        if (configManager.getAfkTimeSeconds() > 0) {
            AfkTracker.init(this);
            getLogger().info("AFK tracker initialised (" + configManager.getAfkTimeSeconds() + "s timeout)");
        }

        if (configManager.isRequireAllPlayersOnline()) {
            OfflinePlayerTracker.init(this);
            getLogger().info("Offline player tracker initialised for require-all-players-online");
        }

        getLogger().info("Onlysleep v" + version() + " by Demonz Development enabled!");
        getLogger().info("Running on " + platform.getDisplayName() + " " + PlatformAdapter.getMinecraftVersion());
        getLogger().info("Please consider joining our Discord server! We really need your support to keep Onlysleep alive: https://discord.gg/qkvkEaPryF");
        initializeSeasonal();
    }

    @Override
    public void onDisable() {
        if (halloween != null) halloween.close();
        if (winter != null) winter.close();
        if (updateCheckerTask != null) {
            updateCheckerTask.cancel();
            updateCheckerTask = null;
        }
        if (sleepManager != null) {
            sleepManager.restoreGamerules();
            sleepManager.shutdown();
        }
        OfflinePlayerTracker.shutdown();
        AfkTracker.shutdown();
        notifiedUpdatePlayers.clear();
        cachedLatestVersion = null;
        instance = null;
        getLogger().info("Onlysleep v" + version() + " disabled!");
    }

    private void initializeSeasonal() {
        Runnable notifyOps = () -> SchedulerAdapter.runGlobalTask(this, () ->
            Bukkit.getOnlinePlayers().forEach(player ->
                SchedulerAdapter.runPlayerTask(this, player, () -> greetSeasonal(player))));
        halloween = new HalloweenEasterEgg("Onlysleep", getLogger()::info, notifyOps);
        winter = new WinterEasterEgg("Onlysleep", getLogger()::info, notifyOps);
        getServer().getPluginManager().registerEvents(new Listener() {
            @EventHandler
            public void onJoin(PlayerJoinEvent event) {
                greetSeasonal(event.getPlayer());
                notifyUpdateOnJoin(event.getPlayer());
            }
        }, this);
        halloween.start();
        winter.start();
    }

    private void greetSeasonal(org.bukkit.entity.Player player) {
        if (!player.isOnline() || (!player.isOp() && !player.hasPermission("onlysleep.admin"))) {
            return;
        }
        HalloweenEasterEgg currentHalloween = halloween;
        if (currentHalloween != null) {
            currentHalloween.greetPlayer(player.getUniqueId(), message ->
                player.sendMessage(LegacyText.colorize("[Onlysleep] " + message)));
        }
        WinterEasterEgg currentWinter = winter;
        if (currentWinter != null) {
            currentWinter.greetPlayer(player.getUniqueId(), message ->
                player.sendMessage(LegacyText.colorize("[Onlysleep] " + message)));
        }
    }

    private void notifyUpdateOnJoin(org.bukkit.entity.Player player) {
        String latest = cachedLatestVersion;
        if (latest == null || !configManager.isCheckForUpdates()) {
            return;
        }
        if (!player.hasPermission("onlysleep.update")) {
            return;
        }
        if (!notifiedUpdatePlayers.add(player.getUniqueId())) {
            return;
        }
        SchedulerAdapter.runPlayerTask(this, player, () -> {
            if (!player.isOnline()) return;
            sendUpdateNotice(player, latest);
        });
    }

    private void sendUpdateNotice(org.bukkit.entity.Player player, String latest) {
        Map<String, String> placeholders = new HashMap<>();
        placeholders.put("new", latest);
        placeholders.put("current", version());
        player.sendMessage(configManager.getMessage("update.available", placeholders));
        player.sendMessage(configManager.getMessage("update.available-links"));
    }

    private void initializeMetrics() {
        try {
            Metrics metrics = new Metrics(this, 31415);

            metrics.addCustomChart(new SimplePie("server_platform", () -> platform.getDisplayName()));
            metrics.addCustomChart(new SimplePie("sleep_percentage", () -> String.valueOf(configManager.getSleepPercentage())));
            metrics.addCustomChart(new SimplePie("per_world_sleep", () -> String.valueOf(configManager.isPerWorldSleep())));
            metrics.addCustomChart(new SimplePie("boss_bar_enabled", () -> String.valueOf(configManager.isShowBossBar())));
            metrics.addCustomChart(new SimplePie("clear_weather", () -> String.valueOf(configManager.isClearWeather())));

            getLogger().info("bStats metrics initialized (ID: 31415)");
        } catch (Exception e) {
            getLogger().warning("Failed to initialize bStats: " + e.getMessage());
        }
    }

    private void registerPlaceholderExpansion() {
        try {
            if (Bukkit.getPluginManager().getPlugin("PlaceholderAPI") != null) {
                new SleepPlaceholderExpansion(this).register();
                getLogger().info("PlaceholderAPI expansion registered!");
            }
        } catch (Exception e) {
            getLogger().warning("Failed to register PlaceholderAPI expansion: " + e.getMessage());
        }
    }

    private void registerWorldLifecycleListener() {
        getServer().getPluginManager().registerEvents(new Listener() {
            @EventHandler
            public void onWorldLoad(WorldLoadEvent event) {
                if (sleepManager != null) {
                    sleepManager.applyGamerule(event.getWorld());
                }
            }

            @EventHandler
            public void onWorldUnload(WorldUnloadEvent event) {
                if (sleepManager != null) {
                    sleepManager.cleanupWorld(event.getWorld());
                }
            }
        }, this);
    }

    private void checkForUpdates() {
        if (updateChecker == null) return;

        updateChecker.checkAsync().thenAccept(result -> {
            if (result.isUpdateAvailable()) {
                String source = result.getSource() != null ? " [" + result.getSource() + "]" : "";
                getLogger().info("Update available: " + result.getLatestVersion() +
                    " (Current: " + version() + ")" + source);
                getLogger().info("Download at: https://modrinth.com/plugin/onlysleep");
                getLogger().info("Project page: https://demonz.org/projects/onlysleep");

                final String finalNew = result.getLatestVersion();
                SchedulerAdapter.runGlobalTask(this, () -> {
                    if (!finalNew.equals(cachedLatestVersion)) {
                        notifiedUpdatePlayers.clear();
                        cachedLatestVersion = finalNew;
                    }
                    Bukkit.getOnlinePlayers().stream()
                        .filter(p -> p.hasPermission("onlysleep.update"))
                        .forEach(p -> {
                            notifiedUpdatePlayers.add(p.getUniqueId());
                            SchedulerAdapter.runPlayerTask(this, p, () -> {
                                if (!p.isOnline()) return;
                                sendUpdateNotice(p, finalNew);
                            });
                        });
                });
            } else if (result.isFailed()) {
                getLogger().warning(result.getMessage());
            } else {
                cachedLatestVersion = null;
                getLogger().info(result.getMessage());
            }
        }).exceptionally(throwable -> {
            getLogger().warning("Update check failed: " + throwable.getMessage());
            return null;
        });
    }

    public static Onlysleep getInstance() {
        return instance;
    }

    public String version() {
        return getPluginMeta().getVersion();
    }

    public List<String> authors() {
        return getPluginMeta().getAuthors();
    }

    public SleepManager getSleepManager() {
        return sleepManager;
    }

    public ConfigManager getConfigManager() {
        return configManager;
    }

    public PlatformAdapter.ServerPlatform getPlatform() {
        return platform;
    }

    public UpdateChecker getUpdateChecker() {
        return updateChecker;
    }
}
