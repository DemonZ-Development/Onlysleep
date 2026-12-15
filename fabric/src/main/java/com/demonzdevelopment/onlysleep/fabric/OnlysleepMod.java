package com.demonzdevelopment.onlysleep.fabric;

import com.demonzdevelopment.onlysleep.fabric.command.OnlysleepCommands;
import com.demonzdevelopment.onlysleep.fabric.config.FabricConfigManager;
import com.demonzdevelopment.onlysleep.fabric.scheduler.TaskScheduler;
import com.demonzdevelopment.onlysleep.fabric.tracker.AfkTracker;
import com.demonzdevelopment.onlysleep.fabric.tracker.OfflinePlayerTracker;
import com.demonzdevelopment.onlysleep.fabric.util.LegacyText;
import com.demonzdevelopment.onlysleep.fabric.util.UpdateChecker;
import com.demonzdevelopment.onlysleep.seasonal.HalloweenEasterEgg;
import com.demonzdevelopment.onlysleep.seasonal.WinterEasterEgg;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.server.MinecraftServer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.file.Path;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class OnlysleepMod implements ModInitializer {

    public static final String MOD_ID = "onlysleep";
    private static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);
    private static OnlysleepMod instance;

    private final FabricConfigManager configManager =
        new FabricConfigManager(configDir());

    private final TaskScheduler scheduler = new TaskScheduler();
    private final PermissionHandler permissions = new PermissionHandler(this);
    private final SleepManager sleepManager = new SleepManager(this);
    private final SleepListener listener = new SleepListener(this, sleepManager);

    private UpdateChecker updateChecker;
    private TaskScheduler.Task updateCheckerTask;
    private volatile HalloweenEasterEgg halloween;
    private volatile WinterEasterEgg winter;
    private volatile String cachedLatestVersion;
    private final Set<UUID> notifiedUpdatePlayers = ConcurrentHashMap.newKeySet();
    private long tickCounter = 0;

    private volatile MinecraftServer server;

    public static OnlysleepMod getInstance() { return instance; }

    @Override
    public void onInitialize() {
        if (FabricLoader.getInstance().getEnvironmentType() == EnvType.CLIENT) {
            LOGGER.info("Onlysleep is server-side only, skipping client init");
            return;
        }
        instance = this;

        configManager.load();
        LOGGER.info("Onlysleep {} for Fabric loaded, config ready", version());

        listener.register();

        ServerTickEvents.END_SERVER_TICK.register(server -> {
            tickCounter++;
            scheduler.tickServer();
            AfkTracker.sample(server, tickCounter);
            OfflinePlayerTracker.tick(tickCounter);
        });

        ServerLifecycleEvents.SERVER_STARTING.register(server -> {
            this.server = server;
            sleepManager.applyGamerules(server);

            if (configManager.getAfkTimeSeconds() > 0) {
                AfkTracker.init(configManager.getAfkTimeSeconds());
                LOGGER.info("AFK tracker initialised ({}s timeout)", configManager.getAfkTimeSeconds());
            }
            if (configManager.isRequireAllPlayersOnline()) {
                OfflinePlayerTracker.init(server);
                LOGGER.info("Offline player tracker initialised for require-all-players-online");
            }
        });

        ServerLifecycleEvents.SERVER_STARTED.register(server -> {
            Runnable notifyOps = () -> server.execute(() ->
                server.getPlayerList().getPlayers().forEach(this::greetSeasonal));
            halloween = new HalloweenEasterEgg("Onlysleep-Fabric", LOGGER::info, notifyOps);
            winter = new WinterEasterEgg("Onlysleep-Fabric", LOGGER::info, notifyOps);
            halloween.start();
            winter.start();
        });
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
            greetSeasonal(handler.player);
            notifyUpdateOnJoin(handler.player);
        });

        ServerLifecycleEvents.SERVER_STOPPING.register(server -> {
            if (halloween != null) halloween.close();
            if (winter != null) winter.close();
        });
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> shutdown());

        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) ->
            new OnlysleepCommands(this).register(dispatcher));

        updateChecker = new UpdateChecker(version(), minecraftVersion());

        if (configManager.isCheckForUpdates()) {
            checkForUpdates();

            updateCheckerTask = scheduler.runTimer(288000L, 288000L, this::checkForUpdates);
        }

        LOGGER.info("Onlysleep v{} by Demonz Development initialised", version());
        LOGGER.info("Please consider joining our Discord server! We really need your support to keep Onlysleep alive: https://discord.gg/qkvkEaPryF");
    }

    private void greetSeasonal(net.minecraft.server.level.ServerPlayer player) {
        if (!permissions.isHalloweenRecipient(player)) {
            return;
        }
        HalloweenEasterEgg currentHalloween = halloween;
        if (currentHalloween != null) {
            currentHalloween.greetPlayer(player.getUUID(), message -> player.sendSystemMessage(
                LegacyText.of("[Onlysleep] " + message)));
        }
        WinterEasterEgg currentWinter = winter;
        if (currentWinter != null) {
            currentWinter.greetPlayer(player.getUUID(), message -> player.sendSystemMessage(
                LegacyText.of("[Onlysleep] " + message)));
        }
    }

    private void notifyUpdateOnJoin(net.minecraft.server.level.ServerPlayer player) {
        String latest = cachedLatestVersion;
        if (latest == null || !configManager.isCheckForUpdates()) {
            return;
        }
        if (!permissions.shouldNotifyUpdates(player)) {
            return;
        }
        if (!notifiedUpdatePlayers.add(player.getUUID())) {
            return;
        }
        sendUpdateNotice(player, latest);
    }

    private void sendUpdateNotice(net.minecraft.server.level.ServerPlayer player, String latest) {
        java.util.Map<String, String> ph = new java.util.HashMap<>();
        ph.put("new", latest);
        ph.put("current", version());
        player.sendSystemMessage(configManager.getMessage("update.available", ph));
        player.sendSystemMessage(configManager.getMessage("update.available-links"));
    }

    private void shutdown() {
        if (halloween != null) halloween.close();
        if (winter != null) winter.close();
        if (updateCheckerTask != null) {
            updateCheckerTask.cancel();
            updateCheckerTask = null;
        }
        sleepManager.restoreGamerules();
        sleepManager.shutdown();
        OfflinePlayerTracker.shutdown();
        AfkTracker.shutdown();
        scheduler.cancelAll();
        notifiedUpdatePlayers.clear();
        cachedLatestVersion = null;
        server = null;
        instance = null;
        LOGGER.info("Onlysleep v{} disabled", version());
    }

    private void checkForUpdates() {
        if (updateChecker == null) return;

        updateChecker.checkAsync().thenAccept(result -> {
            if (result.updateAvailable()) {
                String source = result.source() != null ? " [" + result.source() + "]" : "";
                LOGGER.info("Update available: {} (Current: {}){}", result.latestVersion(), version(), source);
                LOGGER.info("Download at: https://modrinth.com/mod/onlysleep");
                LOGGER.info("Project page: https://demonz.org/projects/onlysleep");

                String latest = result.latestVersion();
                scheduler.runSync(() -> {
                    if (!latest.equals(cachedLatestVersion)) {
                        notifiedUpdatePlayers.clear();
                        cachedLatestVersion = latest;
                    }
                    MinecraftServer srv = server;
                    if (srv == null) return;
                    srv.getPlayerList().getPlayers().stream()
                        .filter(p -> permissions.shouldNotifyUpdates(p))
                        .forEach(p -> {
                            notifiedUpdatePlayers.add(p.getUUID());
                            sendUpdateNotice(p, latest);
                        });
                });
            } else if (result.failed()) {
                LOGGER.warn(result.message());
            } else {
                cachedLatestVersion = null;
                LOGGER.info(result.message());
            }
        }).exceptionally(throwable -> {
            LOGGER.warn("Update check failed: {}", throwable.getMessage());
            return null;
        });
    }

    public static Path configDir() {
        return FabricLoader.getInstance().getConfigDir().resolve(MOD_ID);
    }

    public String version() {
        return FabricLoader.getInstance().getModContainer(MOD_ID)
            .map(c -> c.getMetadata().getVersion().toString())
            .orElse("?.?.?");
    }

    public String minecraftVersion() {
        return FabricLoader.getInstance().getModContainer("minecraft")
            .map(c -> c.getMetadata().getVersion().toString())
            .orElse("unknown");
    }

    public Logger logger() {
        return LOGGER;
    }

    public FabricConfigManager config() {
        return configManager;
    }

    public TaskScheduler scheduler() {
        return scheduler;
    }

    public PermissionHandler permissions() {
        return permissions;
    }

    public SleepManager sleepManager() {
        return sleepManager;
    }

    public UpdateChecker updateChecker() {
        return updateChecker;
    }

    public MinecraftServer server() {
        return server;
    }
}
