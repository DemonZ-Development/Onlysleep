package com.demonzdevelopment.onlysleep.fabric;

import com.demonzdevelopment.onlysleep.fabric.config.FabricConfigManager;
import com.demonzdevelopment.onlysleep.fabric.util.LegacyText;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.BossEvent;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.monster.Phantom;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Predicate;

final class SleepEffects {

    private final OnlysleepMod mod;
    private final FabricConfigManager config;
    private final Map<ServerLevel, ServerBossEvent> worldBossBars = new ConcurrentHashMap<>();

    SleepEffects(OnlysleepMod mod, FabricConfigManager config) {
        this.mod = mod;
        this.config = config;
    }

    void playSound(ServerLevel level, String soundId, float volume, float pitch) {
        SoundEvent sound = resolveSound(soundId);
        if (sound == null) {
            mod.logger().warn("Invalid sound: {}", soundId);
            return;
        }
        for (ServerPlayer player : level.players()) {
            player.level().playSound(null, player.blockPosition(), sound, SoundSource.PLAYERS, volume, pitch);
        }
    }

    static SoundEvent resolveSound(String soundId) {
        try {
            Identifier id = Identifier.parse(soundId.toLowerCase(Locale.ROOT));
            if (BuiltInRegistries.SOUND_EVENT.containsKey(id)) {
                return BuiltInRegistries.SOUND_EVENT.getValue(id);
            }
        } catch (Exception ignored) {
        }
        return null;
    }

    void showSkipTitle(ServerLevel level, String playerName) {
        MutableComponent title = LegacyText.of(
            config.getTitleMessage().replace("%player%", playerName));
        MutableComponent subtitle = LegacyText.of(
            config.getSubtitleMessage().replace("%player%", playerName));

        for (ServerPlayer player : level.players()) {
            player.connection.send(new ClientboundSetTitlesAnimationPacket(
                config.getTitleFadeIn(), config.getTitleStay(), config.getTitleFadeOut()));
            player.connection.send(new ClientboundSetSubtitleTextPacket(subtitle));
            player.connection.send(new ClientboundSetTitleTextPacket(title));
        }
    }

    void broadcastSkipMessages(ServerLevel level, String playerName, boolean clearedWeather) {
        Map<String, String> ph = new HashMap<>();
        ph.put("player", playerName);

        MutableComponent clearingMsg = clearedWeather
            ? config.getMessage("weather.clearing", ph) : null;
        MutableComponent skipMsg = config.getMessage("sleep.enough-sleeping", ph);

        for (ServerPlayer p : level.players()) {
            if (clearingMsg != null) p.sendSystemMessage(clearingMsg);
            p.sendSystemMessage(skipMsg);
        }
    }

    void showBossBar(ServerLevel level, String playerName) {
        removeBossBar(level);

        Map<String, String> ph = new HashMap<>();
        ph.put("player", playerName);

        ServerBossEvent bossBar = new ServerBossEvent(
            UUID.randomUUID(),
            config.getRawMessage("boss-bar.title", ph),
            parseBarColor(config.getBossBarColor()),
            parseBarOverlay(config.getBossBarStyle())
        );
        bossBar.setProgress(0.0f);

        for (ServerPlayer player : level.players()) {
            if (mod.permissions().isExempt(player)) continue;
            bossBar.addPlayer(player);
        }

        worldBossBars.put(level, bossBar);
    }

    void updateBossBar(ServerLevel level, int current, int total, String playerName) {
        ServerBossEvent bossBar = worldBossBars.get(level);
        if (bossBar == null) return;

        float progress = total > 0 ? (float) Math.min(1.0, (double) current / total) : 1.0f;
        bossBar.setProgress(progress);

        Map<String, String> ph = new HashMap<>();
        ph.put("player", playerName);
        bossBar.setName(config.getRawMessage("boss-bar.title", ph));
    }

    void setBossBarProgress(ServerLevel level, double progress) {
        ServerBossEvent bar = worldBossBars.get(level);
        if (bar != null) {
            bar.setProgress((float) Math.min(1.0, progress));
        }
    }

    void updateActionBar(ServerLevel level, int current, int total, Predicate<ServerPlayer> sleeper) {
        if (!config.isShowActionBar()) return;

        String bar = "";
        if (config.isShowProgressBar()) {
            bar = config.buildProgressBar(current, total);
        }

        MutableComponent actionMsg = config.getRawMessage("sleep.progress-bar", Map.of(
            "bar", bar,
            "count", String.valueOf(current),
            "required", String.valueOf(total)
        ));

        boolean sleeperOnly = config.isActionBarSleeperOnly();
        for (ServerPlayer player : level.players()) {
            if (sleeperOnly) {
                if (sleeper.test(player)) {
                    player.sendSystemMessage(actionMsg, true);
                }
            } else if (!mod.permissions().isExempt(player)) {
                player.sendSystemMessage(actionMsg, true);
            }
        }
    }

    void removeBossBar(ServerLevel level) {
        ServerBossEvent bar = worldBossBars.remove(level);
        if (bar != null) {
            bar.removeAllPlayers();
            bar.setVisible(false);
        }
    }

    void clearPhantoms(ServerLevel level) {
        List<Phantom> phantoms = new ArrayList<>();
        for (Entity entity : level.getAllEntities()) {
            if (entity instanceof Phantom phantom && phantom.isAlive()) {
                phantoms.add(phantom);
            }
        }
        phantoms.forEach(Entity::discard);
    }

    void shutdown() {
        worldBossBars.values().forEach(bar -> {
            bar.removeAllPlayers();
            bar.setVisible(false);
        });
        worldBossBars.clear();
    }

    private static BossEvent.BossBarColor parseBarColor(String name) {
        try {
            return BossEvent.BossBarColor.valueOf(name.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            return BossEvent.BossBarColor.BLUE;
        }
    }

    private static BossEvent.BossBarOverlay parseBarOverlay(String name) {
        return switch (name.toUpperCase(Locale.ROOT)) {
            case "SEGMENTED_6", "NOTCHED_6" -> BossEvent.BossBarOverlay.NOTCHED_6;
            case "SEGMENTED_10", "NOTCHED_10" -> BossEvent.BossBarOverlay.NOTCHED_10;
            case "SEGMENTED_12", "NOTCHED_12" -> BossEvent.BossBarOverlay.NOTCHED_12;
            case "SEGMENTED_20", "NOTCHED_20" -> BossEvent.BossBarOverlay.NOTCHED_20;
            default -> BossEvent.BossBarOverlay.PROGRESS;
        };
    }
}
