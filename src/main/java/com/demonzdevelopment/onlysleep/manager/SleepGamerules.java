package com.demonzdevelopment.onlysleep.manager;

import com.demonzdevelopment.onlysleep.Onlysleep;
import com.demonzdevelopment.onlysleep.config.ConfigManager;
import com.demonzdevelopment.onlysleep.util.PlatformAdapter;
import com.demonzdevelopment.onlysleep.util.SchedulerAdapter;
import org.bukkit.Bukkit;
import org.bukkit.GameRule;
import org.bukkit.World;

import java.util.HashSet;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

final class SleepGamerules {

    interface GameruleAccess {
        Integer get(World world);

        void set(World world, int value);
    }

    static final class BukkitGameruleAccess implements GameruleAccess {
        private GameRule<Integer> rule;

        @Override
        public Integer get(World world) {
            return world.getGameRuleValue(rule());
        }

        @Override
        public void set(World world, int value) {
            world.setGameRule(rule(), value);
        }

        private GameRule<Integer> rule() {
            if (rule == null) {
                rule = resolve();
            }
            return rule;
        }

        @SuppressWarnings({"unchecked", "removal"})
        private static GameRule<Integer> resolve() {
            try {
                Class<?> gameRules = Class.forName("org.bukkit.GameRules");
                return (GameRule<Integer>) gameRules.getField("PLAYERS_SLEEPING_PERCENTAGE").get(null);
            } catch (ClassNotFoundException e) {
                return GameRule.PLAYERS_SLEEPING_PERCENTAGE;
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException("Unable to resolve players sleeping percentage gamerule", e);
            }
        }
    }

    private final Onlysleep plugin;
    private final ConfigManager configManager;
    private final GameruleAccess access;
    private final Map<World, Integer> originalValues = new ConcurrentHashMap<>();

    SleepGamerules(Onlysleep plugin, ConfigManager configManager, GameruleAccess access) {
        this.plugin = plugin;
        this.configManager = configManager;
        this.access = access;
    }

    void applyAll() {
        SchedulerAdapter.executeGlobal(plugin, () -> {
            boolean manageGamerule = configManager.isManageGamerule();

            for (World world : new HashSet<>(originalValues.keySet())) {
                if (!manageGamerule || !configManager.isWorldEnabled(world.getName())) {
                    restoreSync(world);
                }
            }

            if (!manageGamerule) {
                return;
            }

            for (World world : Bukkit.getWorlds()) {
                applySync(world);
            }
        });
    }

    void apply(World world) {
        SchedulerAdapter.executeGlobal(plugin, () -> applySync(world));
    }

    private void applySync(World world) {
        if (!configManager.isManageGamerule()
                || !configManager.isWorldEnabled(world.getName())) {
            restoreSync(world);
            return;
        }

        Integer current = access.get(world);
        if (current == null) {
            return;
        }

        originalValues.putIfAbsent(world, current);
        access.set(world, 101);
    }

    void restoreAll() {
        SchedulerAdapter.executeGlobal(plugin, () -> {
            for (World world : new HashSet<>(originalValues.keySet())) {
                restoreSync(world);
            }
        });
    }

    void restore(World world) {
        SchedulerAdapter.executeGlobal(plugin, () -> restoreSync(world));
    }

    private void restoreSync(World world) {
        Integer original = originalValues.remove(world);
        if (original != null) {
            if (PlatformAdapter.isFolia() && !SchedulerAdapter.isGlobalTickThread() && (plugin == null || !plugin.isEnabled())) {
                return;
            }
            access.set(world, original);
        }
    }

    Integer currentValue(World world) {
        return access.get(world);
    }
}
