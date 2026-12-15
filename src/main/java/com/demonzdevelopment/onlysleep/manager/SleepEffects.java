package com.demonzdevelopment.onlysleep.manager;

import com.demonzdevelopment.onlysleep.Onlysleep;
import com.demonzdevelopment.onlysleep.config.ConfigManager;
import com.demonzdevelopment.onlysleep.util.PlatformAdapter;
import com.demonzdevelopment.onlysleep.util.SchedulerAdapter;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import net.kyori.adventure.title.Title;
import org.bukkit.Bukkit;
import org.bukkit.NamespacedKey;
import org.bukkit.Registry;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.boss.BossBar;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Phantom;
import org.bukkit.entity.Player;

import java.time.Duration;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Predicate;

public final class SleepEffects {

    private static final LegacyComponentSerializer LEGACY =
        LegacyComponentSerializer.legacySection();
    private static final LegacyComponentSerializer LEGACY_AMPERSAND =
        LegacyComponentSerializer.legacyAmpersand();

    private final Onlysleep plugin;
    private final ConfigManager configManager;
    private final Map<World, BossBar> worldBossBars = new ConcurrentHashMap<>();

    SleepEffects(Onlysleep plugin, ConfigManager configManager) {
        this.plugin = plugin;
        this.configManager = configManager;
    }

    static String displayName(Player player) {
        return LEGACY.serialize(player.displayName());
    }

    public static List<Player> worldPlayers(World world) {
        if (world == null) {
            return List.of();
        }
        if (PlatformAdapter.isFolia()) {
            List<Player> matched = new ArrayList<>();
            for (Player player : Bukkit.getOnlinePlayers()) {
                if (world.equals(player.getWorld())) {
                    matched.add(player);
                }
            }
            return matched;
        }
        return world.getPlayers();
    }

    private static Sound resolveSound(String soundName) {
        if (soundName == null || soundName.isEmpty()) return null;
        NamespacedKey key = NamespacedKey.fromString(soundName.toLowerCase(Locale.ROOT));
        Sound sound = key == null ? null : Registry.SOUNDS.get(key);
        if (sound != null) return sound;
        try {
            return (Sound) Sound.class.getField(soundName).get(null);
        } catch (ReflectiveOperationException | RuntimeException ignored) {
            return null;
        }
    }

    void playSound(World world, String soundName, float volume, float pitch) {
        Sound sound = resolveSound(soundName);
        if (sound == null) {
            plugin.getLogger().warning("Invalid sound: " + soundName);
            return;
        }
        for (Player player : worldPlayers(world)) {
            SchedulerAdapter.executeEntity(plugin, player, () -> {
                if (PlatformAdapter.isFolia() && !player.isOnline()) return;
                player.playSound(player.getLocation(), sound, volume, pitch);
            });
        }
    }

    void playSkipSound(World world) {
        playSound(world, configManager.getSkipSound(),
            configManager.getSkipSoundVolume(), configManager.getSkipSoundPitch());
    }

    void showSkipTitle(World world, String playerName) {
        Component title = LEGACY_AMPERSAND.deserialize(
            configManager.getTitleMessage().replace("%player%", playerName));
        Component subtitle = LEGACY_AMPERSAND.deserialize(
            configManager.getSubtitleMessage().replace("%player%", playerName));
        Title.Times times = Title.Times.times(
            Duration.ofMillis(configManager.getTitleFadeIn() * 50L),
            Duration.ofMillis(configManager.getTitleStay() * 50L),
            Duration.ofMillis(configManager.getTitleFadeOut() * 50L));
        Title prepared = Title.title(title, subtitle, times);

        for (Player player : worldPlayers(world)) {
            SchedulerAdapter.executeEntity(plugin, player, () -> {
                if (PlatformAdapter.isFolia() && !player.isOnline()) return;
                player.showTitle(prepared);
            });
        }
    }

    void broadcastMessage(World world, String message) {
        for (Player player : worldPlayers(world)) {
            SchedulerAdapter.executeEntity(plugin, player, () -> {
                if (PlatformAdapter.isFolia() && !player.isOnline()) return;
                player.sendMessage(message);
            });
        }
    }

    void broadcastSkipMessages(World world, String playerName, boolean clearedWeather) {
        Map<String, String> placeholders = new HashMap<>();
        placeholders.put("player", playerName);

        String clearingMsg = clearedWeather ? configManager.getMessage("weather.clearing", placeholders) : null;
        String skipMsg = configManager.getMessage("sleep.enough-sleeping", placeholders);

        for (Player player : worldPlayers(world)) {
            SchedulerAdapter.executeEntity(plugin, player, () -> {
                if (PlatformAdapter.isFolia() && !player.isOnline()) return;
                if (clearingMsg != null) player.sendMessage(clearingMsg);
                player.sendMessage(skipMsg);
            });
        }
    }

    void showBossBar(World world, String playerName) {
        removeBossBar(world);

        BossBar bossBar = Bukkit.createBossBar(
            configManager.getRawMessage("boss-bar.title", Map.of("player", playerName)),
            configManager.getBossBarColor(),
            configManager.getBossBarStyle()
        );

        for (Player player : worldPlayers(world)) {
            if (player.hasPermission("onlysleep.exempt")) continue;
            bossBar.addPlayer(player);
        }

        worldBossBars.put(world, bossBar);
    }

    void updateBossBar(World world, int current, int total, String playerName) {
        BossBar bossBar = worldBossBars.get(world);
        if (bossBar == null) return;

        double progress = total > 0 ? Math.min(1.0, (double) current / total) : 1.0;
        bossBar.setProgress(progress);
        bossBar.setTitle(configManager.getRawMessage("boss-bar.title", Map.of("player", playerName)));
    }

    void setBossBarProgress(World world, double progress) {
        BossBar bar = worldBossBars.get(world);
        if (bar != null) {
            bar.setProgress(Math.min(1.0, progress));
        }
    }

    void updateActionBar(World world, int current, int total, Predicate<Player> sleeper) {
        if (!configManager.isShowActionBar()) return;

        String bar = "";
        if (configManager.isShowProgressBar()) {
            bar = configManager.buildProgressBar(current, total);
        }

        String actionMsg = configManager.getRawMessage("sleep.progress-bar", Map.of(
            "bar", bar,
            "count", String.valueOf(current),
            "required", String.valueOf(total)
        ));
        Component actionComponent = LEGACY.deserialize(actionMsg);

        boolean sleeperOnly = configManager.isActionBarSleeperOnly();
        for (Player player : worldPlayers(world)) {
            if (sleeperOnly) {
                if (!sleeper.test(player)) continue;
            } else if (player.hasPermission("onlysleep.exempt")) {
                continue;
            }
            SchedulerAdapter.executeEntity(plugin, player, () -> {
                if (PlatformAdapter.isFolia() && !player.isOnline()) return;
                try {
                    player.sendActionBar(actionComponent);
                } catch (NoSuchMethodError | NoClassDefFoundError e) {
                    player.sendMessage(actionMsg);
                }
            });
        }
    }

    void removeBossBar(World world) {
        BossBar bar = worldBossBars.remove(world);
        if (bar != null) bar.removeAll();
    }

    void clearPhantoms(World world) {
        if (!PlatformAdapter.isFolia()) {
            for (Phantom phantom : world.getEntitiesByClass(Phantom.class)) {
                phantom.remove();
            }
            return;
        }
        for (Player player : worldPlayers(world)) {
            SchedulerAdapter.executeEntity(plugin, player, () -> {
                if (!player.isOnline()) return;
                for (Entity entity : player.getNearbyEntities(48.0, 48.0, 48.0)) {
                    if (entity instanceof Phantom phantom) {
                        SchedulerAdapter.executeEntity(plugin, phantom, phantom::remove);
                    }
                }
            });
        }
    }

    void shutdown() {
        worldBossBars.values().forEach(BossBar::removeAll);
        worldBossBars.clear();
    }
}
