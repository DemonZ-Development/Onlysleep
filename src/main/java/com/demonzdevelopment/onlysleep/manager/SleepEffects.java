package com.demonzdevelopment.onlysleep.manager;

import com.demonzdevelopment.onlysleep.Onlysleep;
import com.demonzdevelopment.onlysleep.config.ConfigManager;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import net.kyori.adventure.title.Title;
import org.bukkit.NamespacedKey;
import org.bukkit.Registry;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.boss.BossBar;
import org.bukkit.entity.Player;

import java.time.Duration;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Predicate;

final class SleepEffects {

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
        for (Player player : world.getPlayers()) {
            player.playSound(player.getLocation(), sound, volume, pitch);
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

        for (Player player : world.getPlayers()) {
            player.showTitle(Title.title(title, subtitle, times));
        }
    }

    void broadcastSkipMessages(World world, String playerName, boolean clearedWeather) {
        Map<String, String> placeholders = new HashMap<>();
        placeholders.put("player", playerName);

        String clearingMsg = clearedWeather ? configManager.getMessage("weather.clearing", placeholders) : null;
        String skipMsg = configManager.getMessage("sleep.enough-sleeping", placeholders);

        for (Player p : world.getPlayers()) {
            if (clearingMsg != null) p.sendMessage(clearingMsg);
            p.sendMessage(skipMsg);
        }
    }

    void showBossBar(World world, String playerName) {
        removeBossBar(world);

        BossBar bossBar = org.bukkit.Bukkit.createBossBar(
            configManager.getRawMessage("boss-bar.title", Map.of("player", playerName)),
            configManager.getBossBarColor(),
            configManager.getBossBarStyle()
        );

        for (Player player : world.getPlayers()) {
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

        boolean sleeperOnly = configManager.isActionBarSleeperOnly();
        for (Player player : world.getPlayers()) {
            if (sleeperOnly) {
                if (!sleeper.test(player)) continue;
            } else if (player.hasPermission("onlysleep.exempt")) {
                continue;
            }
            try {
                player.sendActionBar(LEGACY.deserialize(actionMsg));
            } catch (NoSuchMethodError | NoClassDefFoundError e) {

                player.sendMessage(actionMsg);
            }
        }
    }

    void removeBossBar(World world) {
        BossBar bar = worldBossBars.remove(world);
        if (bar != null) bar.removeAll();
    }

    void clearPhantoms(World world) {
        for (org.bukkit.entity.Phantom phantom : world.getEntitiesByClass(org.bukkit.entity.Phantom.class)) {
            phantom.remove();
        }
    }

    void shutdown() {
        worldBossBars.values().forEach(BossBar::removeAll);
        worldBossBars.clear();
    }
}
