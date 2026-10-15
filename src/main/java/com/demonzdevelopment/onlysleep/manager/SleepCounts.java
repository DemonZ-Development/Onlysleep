package com.demonzdevelopment.onlysleep.manager;

import com.demonzdevelopment.onlysleep.config.ConfigManager;
import com.demonzdevelopment.onlysleep.util.AfkTracker;
import com.demonzdevelopment.onlysleep.util.OfflinePlayerTracker;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.World;
import org.bukkit.entity.Player;

import java.util.Map;
import java.util.Set;
import java.util.UUID;

final class SleepCounts {

    private final ConfigManager configManager;
    private final Map<World, Set<UUID>> sleepingPlayers;

    SleepCounts(ConfigManager configManager, Map<World, Set<UUID>> sleepingPlayers) {
        this.configManager = configManager;
        this.sleepingPlayers = sleepingPlayers;
    }

    int getRequiredSleepingCount(World world) {

        if (configManager.isRequireAllPlayersOnline()) {
            if (OfflinePlayerTracker.hasOfflinePlayers()) {
                return Integer.MAX_VALUE;
            }
        }

        int total = getTotalPlayerCount(world);

        int percentage = configManager.getSleepPercentage();
        if (percentage <= 0) return 1;
        if (percentage >= 100) return Math.max(1, total);

        return Math.max(1, (int) Math.ceil(total * percentage / 100.0));
    }

    int getSleepingCount(World world) {
        Set<UUID> sleeping = sleepingPlayers.get(world);

        int count = 0;

        if (sleeping != null) {
            for (UUID uuid : sleeping) {
                Player player = Bukkit.getPlayer(uuid);
                if (player != null && player.isOnline()) {
                    count++;
                }
            }
        }

        if (configManager.isCountAfkAsSleeping()) {
            for (Player player : Bukkit.getOnlinePlayers()) {
                if (configManager.isPerWorldSleep() && !player.getWorld().equals(world)) continue;
                if (player.hasPermission("onlysleep.exempt")) continue;
                if (isAfk(player) && (sleeping == null || !sleeping.contains(player.getUniqueId()))) {
                    count++;
                }
            }
        }

        return count;
    }

    int getTotalPlayerCount(World world) {

        Player[] onlinePlayers = Bukkit.getOnlinePlayers().toArray(new Player[0]);

        int count = 0;
        for (Player player : onlinePlayers) {

            if (configManager.isPerWorldSleep() && !player.getWorld().equals(world)) continue;

            if (player.hasPermission("onlysleep.exempt")) continue;

            if (player.getGameMode() == GameMode.SPECTATOR && !configManager.isCountSpectators()) continue;
            if (player.getGameMode() == GameMode.CREATIVE && configManager.isIgnoreCreativeMode()) continue;

            GameMode gameMode = player.getGameMode();
            if (gameMode != null && configManager.isGameModeDisabled(gameMode.name())) continue;

            if (player.isFlying() && !configManager.isCountFlying()) continue;

            if (configManager.isExcludeAfkFromTotal() && isAfk(player)) continue;

            count++;
        }
        return count;
    }

    private boolean isAfk(Player player) {

        if (AfkTracker.isAfk(player)) {
            return true;
        }

        if (configManager.isUseEssentialsAfk()) {
            if (player.hasMetadata("afk") && !player.getMetadata("afk").isEmpty()
                    && player.getMetadata("afk").get(0).asBoolean()) {
                return true;
            }
        }

        if (configManager.isUseCmiAfk()) {
            try {
                Class<?> cmiClass = Class.forName("com.Zrips.CMI.CMI");
                Object cmi = cmiClass.getMethod("getInstance").invoke(null);
                Object playerManager = cmi.getClass().getMethod("getPlayerManager").invoke(cmi);
                Object cmiUser = playerManager.getClass().getMethod("getUser", Player.class).invoke(playerManager, player);
                if (cmiUser != null) {
                    boolean isAfk = (boolean) cmiUser.getClass().getMethod("isAfk").invoke(cmiUser);
                    if (isAfk) return true;
                }
            } catch (Exception ignored) {}
        }

        return false;
    }
}
