package com.demonzdevelopment.onlysleep.manager;

import com.demonzdevelopment.onlysleep.Onlysleep;
import com.demonzdevelopment.onlysleep.config.ConfigManager;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;
import org.bukkit.scheduler.BukkitScheduler;
import org.bukkit.scheduler.BukkitTask;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.mockStatic;

@ExtendWith(MockitoExtension.class)
@SuppressWarnings("removal")
abstract class SleepManagerTestSupport {

    @Mock
    protected Onlysleep plugin;

    @Mock
    protected ConfigManager configManager;

    @Mock
    protected World world;

    @Mock
    protected SleepGamerules.GameruleAccess gameruleAccess;

    @Mock
    protected Player player1;

    @Mock
    protected Player player2;

    @Mock
    protected BukkitScheduler scheduler;

    @Mock
    protected BukkitTask bukkitTask;

    protected SleepManager sleepManager;

    protected final UUID uuid1 = UUID.randomUUID();
    protected final UUID uuid2 = UUID.randomUUID();

    @BeforeEach
    void setUp() {
        lenient().when(plugin.getConfigManager()).thenReturn(configManager);
        lenient().when(world.getName()).thenReturn("world");
        lenient().when(player1.getUniqueId()).thenReturn(uuid1);
        lenient().when(player2.getUniqueId()).thenReturn(uuid2);
        lenient().when(player1.getWorld()).thenReturn(world);
        lenient().when(player2.getWorld()).thenReturn(world);
        lenient().when(player1.displayName()).thenReturn(Component.text("Player1"));
        lenient().when(player2.displayName()).thenReturn(Component.text("Player2"));
        lenient().when(player1.getName()).thenReturn("Player1");
        lenient().when(player2.getName()).thenReturn("Player2");
        lenient().when(player1.isOnline()).thenReturn(true);
        lenient().when(player2.isOnline()).thenReturn(true);
        lenient().when(player1.isSleeping()).thenReturn(true);
        lenient().when(player2.isSleeping()).thenReturn(false);
        lenient().when(player1.getGameMode()).thenReturn(GameMode.SURVIVAL);
        lenient().when(player2.getGameMode()).thenReturn(GameMode.SURVIVAL);
        lenient().when(player1.isFlying()).thenReturn(false);
        lenient().when(player2.isFlying()).thenReturn(false);

        lenient().when(scheduler.runTask(any(Plugin.class), any(Runnable.class))).thenReturn(bukkitTask);
        lenient().when(scheduler.runTaskLater(any(Plugin.class), any(Runnable.class), anyLong())).thenReturn(bukkitTask);
        lenient().when(scheduler.runTaskTimer(any(Plugin.class), any(Runnable.class), anyLong(), anyLong())).thenReturn(bukkitTask);
        lenient().when(bukkitTask.isCancelled()).thenReturn(false);

        lenient().when(configManager.isPerWorldSleep()).thenReturn(true);
        lenient().when(configManager.getSleepPercentage()).thenReturn(50);
        lenient().when(configManager.isRequireAllPlayersOnline()).thenReturn(false);
        lenient().when(configManager.isCountAfkAsSleeping()).thenReturn(false);
        lenient().when(configManager.isExcludeAfkFromTotal()).thenReturn(true);
        lenient().when(configManager.isCountSpectators()).thenReturn(false);
        lenient().when(configManager.isCountFlying()).thenReturn(true);
        lenient().when(configManager.isIgnoreCreativeMode()).thenReturn(false);
        lenient().when(configManager.isWorldEnabled(anyString())).thenReturn(true);
        lenient().when(configManager.getMessage(anyString(), any())).thenReturn("message");

        sleepManager = new SleepManager(plugin, configManager, gameruleAccess);
    }

    @AfterEach
    void tearDown() {
        sleepManager.shutdown();
    }

    protected MockedStatic<Bukkit> mockBukkitForTwoPlayers() {
        MockedStatic<Bukkit> bukkit = mockStatic(Bukkit.class);
        bukkit.when(() -> Bukkit.getPlayer(uuid1)).thenReturn(player1);
        bukkit.when(() -> Bukkit.getPlayer(uuid2)).thenReturn(player2);
        bukkit.when(Bukkit::getOnlinePlayers).thenReturn(java.util.Arrays.asList(player1, player2));
        bukkit.when(Bukkit::getScheduler).thenReturn(scheduler);
        return bukkit;
    }
}
