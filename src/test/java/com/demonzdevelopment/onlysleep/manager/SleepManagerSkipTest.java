package com.demonzdevelopment.onlysleep.manager;

import com.demonzdevelopment.onlysleep.util.PlatformAdapter;
import io.papermc.paper.threadedregions.scheduler.EntityScheduler;
import io.papermc.paper.threadedregions.scheduler.GlobalRegionScheduler;
import io.papermc.paper.threadedregions.scheduler.ScheduledTask;
import org.bukkit.Bukkit;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;

import java.lang.reflect.Field;
import java.util.function.Consumer;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class SleepManagerSkipTest extends SleepManagerTestSupport {

    @Test
    void skipNight_populatesSkippingPlayerNames() {
        try (MockedStatic<Bukkit> bukkit = mockBukkitForTwoPlayers()) {
            when(configManager.getSkipType()).thenReturn("instant");
            when(configManager.isResetTime()).thenReturn(true);
            when(configManager.isClearWeather()).thenReturn(false);

            sleepManager.onPlayerBedEnter(player1);

            sleepManager.skipNightForTest(world);

            assertEquals("Player1", sleepManager.getSkippingPlayerNameForTest(world));
        }
    }

    @Test
    void skippingPlayerNames_persistsAfterInitiatorOffline() {
        try (MockedStatic<Bukkit> bukkit = mockBukkitForTwoPlayers()) {
            when(configManager.getSkipType()).thenReturn("instant");
            when(configManager.isResetTime()).thenReturn(true);
            when(configManager.isClearWeather()).thenReturn(false);

            sleepManager.onPlayerBedEnter(player1);
            sleepManager.skipNightForTest(world);

            assertEquals("Player1", sleepManager.getSkippingPlayerNameForTest(world));

            when(Bukkit.getPlayer(uuid1)).thenReturn(null);

            assertEquals("Player1", sleepManager.getSkippingPlayerNameForTest(world));
        }
    }

    @Test
    void cleanupWorld_clearsSkippingPlayerNames() {
        try (MockedStatic<Bukkit> bukkit = mockBukkitForTwoPlayers()) {
            when(configManager.getSkipType()).thenReturn("instant");
            when(configManager.isResetTime()).thenReturn(true);
            when(configManager.isClearWeather()).thenReturn(false);

            sleepManager.onPlayerBedEnter(player1);
            sleepManager.skipNightForTest(world);

            assertEquals("Player1", sleepManager.getSkippingPlayerNameForTest(world));

            sleepManager.cleanupWorld(world);

            assertNull(sleepManager.getSkippingPlayerNameForTest(world));
        }
    }

    @Test
    void clearPhantoms_removesAllPhantomsInWorld() {
        org.bukkit.entity.Phantom phantom1 = mock(org.bukkit.entity.Phantom.class);
        org.bukkit.entity.Phantom phantom2 = mock(org.bukkit.entity.Phantom.class);
        when(world.getEntitiesByClass(org.bukkit.entity.Phantom.class))
            .thenReturn(java.util.Arrays.asList(phantom1, phantom2));

        sleepManager.clearPhantomsForTest(world);

        verify(phantom1).remove();
        verify(phantom2).remove();
    }

    @Test
    void scheduleGradualSkip_populatesGradualSkipStateWithCorrectTotalSteps() {
        try (MockedStatic<Bukkit> bukkit = mockBukkitForTwoPlayers()) {
            when(world.getTime()).thenReturn(15000L);

            Runnable callback = mock(Runnable.class);
            sleepManager.scheduleGradualSkipForTest(world, 1000L, 30, callback);

            assertEquals(334, sleepManager.getGradualSkipTotalStepsForTest(world));
        }
    }

    @Test
    void skipNight_ClearsThunder_IndependentlyOfClearWeather() {
        when(configManager.getSkipType()).thenReturn("instant");
        lenient().when(configManager.isResetTime()).thenReturn(true);
        when(configManager.isClearWeather()).thenReturn(false);
        when(configManager.isClearThunder()).thenReturn(true);
        when(configManager.isResetThunder()).thenReturn(true);
        lenient().when(configManager.isResetWeatherCycle()).thenReturn(false);
        lenient().when(configManager.isPlaySounds()).thenReturn(false);
        lenient().when(configManager.isShowTitle()).thenReturn(false);
        lenient().when(configManager.isShowBossBar()).thenReturn(false);
        when(world.isThundering()).thenReturn(true);
        lenient().when(world.hasStorm()).thenReturn(true);

        try (MockedStatic<Bukkit> bukkit = mockBukkitForTwoPlayers()) {
            sleepManager.onPlayerBedEnter(player1);
            sleepManager.skipNightForTest(world);

            verify(world).setThundering(false);
            verify(world, never()).setStorm(false);
        }
    }

    @Test
    void skipNight_ClearsRain_WhenClearWeatherEnabled() {
        when(configManager.getSkipType()).thenReturn("instant");
        lenient().when(configManager.isResetTime()).thenReturn(true);
        when(configManager.isClearWeather()).thenReturn(true);
        when(configManager.isResetWeather()).thenReturn(true);
        lenient().when(configManager.isResetWeatherCycle()).thenReturn(false);
        when(configManager.isClearThunder()).thenReturn(false);
        lenient().when(configManager.isPlaySounds()).thenReturn(false);
        lenient().when(configManager.isShowTitle()).thenReturn(false);
        lenient().when(configManager.isShowBossBar()).thenReturn(false);
        when(world.hasStorm()).thenReturn(true);
        lenient().when(world.isThundering()).thenReturn(false);

        try (MockedStatic<Bukkit> bukkit = mockBukkitForTwoPlayers()) {
            sleepManager.onPlayerBedEnter(player1);
            sleepManager.skipNightForTest(world);

            verify(world).setStorm(false);
            verify(world, never()).setThundering(false);
        }
    }

    @Test
    void skipNight_DoesNotClearThunder_WhenClearThunderDisabled() {
        when(configManager.isClearWeather()).thenReturn(false);
        when(configManager.isClearThunder()).thenReturn(false);
        when(configManager.isPlaySounds()).thenReturn(false);
        when(configManager.getSkipType()).thenReturn("instant");
        when(configManager.isResetTime()).thenReturn(true);
        lenient().when(world.hasStorm()).thenReturn(false);
        lenient().when(world.isThundering()).thenReturn(true);

        try (MockedStatic<Bukkit> bukkit = mockBukkitForTwoPlayers()) {
            sleepManager.skipNightForTest(world);
            verify(world, never()).setThundering(false);
        }
    }

    @Test
    void cooldownBlocksBedEnterUntilClearedOrBypassedByForceSkip() {
        when(configManager.getSkipType()).thenReturn("instant");
        lenient().when(configManager.isResetTime()).thenReturn(true);
        when(configManager.getSkipCooldownSeconds()).thenReturn(60);
        lenient().when(configManager.isPlaySounds()).thenReturn(false);
        lenient().when(configManager.isShowTitle()).thenReturn(false);
        lenient().when(configManager.isShowBossBar()).thenReturn(false);

        try (MockedStatic<Bukkit> bukkit = mockBukkitForTwoPlayers()) {
            sleepManager.onPlayerBedEnter(player1);
            sleepManager.skipNightForTest(world);

            assertTrue(sleepManager.getRemainingCooldownSeconds(world) > 0);

            sleepManager.onPlayerBedEnter(player2);
            assertFalse(sleepManager.isPlayerSleeping(player2));
            verify(configManager).getMessage(eq("sleep.cooldown"), anyMap());

            sleepManager.forceSkipNight(world);
            verify(world, times(2)).setTime(0L);

            sleepManager.cleanupWorld(world);
            assertEquals(0, sleepManager.getRemainingCooldownSeconds(world));
        }
    }

    @Test
    void actionBarAudienceRespectsSleeperOnlySetting() {
        when(configManager.isShowActionBar()).thenReturn(true);
        when(configManager.isShowProgressBar()).thenReturn(false);
        when(configManager.getRawMessage(eq("sleep.progress-bar"), anyMap())).thenReturn("Sleeping 1/2");
        when(player2.hasPermission("onlysleep.exempt")).thenReturn(false);

        org.bukkit.entity.Player exemptPlayer = mock(org.bukkit.entity.Player.class);
        when(exemptPlayer.getUniqueId()).thenReturn(java.util.UUID.randomUUID());
        when(exemptPlayer.getWorld()).thenReturn(world);
        when(exemptPlayer.hasPermission("onlysleep.exempt")).thenReturn(true);
        when(world.getPlayers()).thenReturn(java.util.Arrays.asList(player1, player2, exemptPlayer));

        try (MockedStatic<Bukkit> bukkit = mockBukkitForTwoPlayers()) {
            sleepManager.onPlayerBedEnter(player1);

            when(configManager.isActionBarSleeperOnly()).thenReturn(true);
            sleepManager.updateSleepStatus(world);
            verify(player1, times(1)).sendActionBar(any(net.kyori.adventure.text.Component.class));
            verify(player2, never()).sendActionBar(any(net.kyori.adventure.text.Component.class));
            verify(exemptPlayer, never()).sendActionBar(any(net.kyori.adventure.text.Component.class));

            when(configManager.isActionBarSleeperOnly()).thenReturn(false);
            sleepManager.updateSleepStatus(world);
            verify(player1, times(2)).sendActionBar(any(net.kyori.adventure.text.Component.class));
            verify(player2, times(1)).sendActionBar(any(net.kyori.adventure.text.Component.class));
            verify(exemptPlayer, never()).sendActionBar(any(net.kyori.adventure.text.Component.class));
        }
    }

    @Test
    void forceSkipCancelsPendingScheduledSkipTask() {
        when(configManager.getSkipType()).thenReturn("instant");
        lenient().when(configManager.isResetTime()).thenReturn(true);
        lenient().when(configManager.isPlaySounds()).thenReturn(false);
        lenient().when(configManager.isShowTitle()).thenReturn(false);
        lenient().when(configManager.isShowBossBar()).thenReturn(false);
        when(configManager.getSkipDelayTicks()).thenReturn(100);

        org.bukkit.scheduler.BukkitTask scheduledTask = mock(org.bukkit.scheduler.BukkitTask.class);
        when(scheduler.runTaskLater(any(), any(Runnable.class), anyLong())).thenReturn(scheduledTask);

        try (MockedStatic<Bukkit> bukkit = mockBukkitForTwoPlayers()) {
            sleepManager.onPlayerBedEnter(player1);
            assertTrue(sleepManager.isSkipScheduled(world));

            sleepManager.forceSkipNight(world);

            verify(scheduledTask).cancel();
            verify(world).setTime(0L);
            assertFalse(sleepManager.isSkipScheduled(world));
        }
    }

    private static void setFoliaFlag(Boolean value) throws Exception {
        Field foliaField = PlatformAdapter.class.getDeclaredField("folia");
        foliaField.setAccessible(true);
        foliaField.set(null, value);
        Field platformField = PlatformAdapter.class.getDeclaredField("platform");
        platformField.setAccessible(true);
        platformField.set(null, null);
    }

    @Test
    void foliaClearPhantomsRoutesThroughEntityScheduler() throws Exception {
        lenient().when(plugin.isEnabled()).thenReturn(true);
        org.bukkit.entity.Phantom phantom = mock(org.bukkit.entity.Phantom.class);
        EntityScheduler playerScheduler = mock(EntityScheduler.class);
        EntityScheduler phantomScheduler = mock(EntityScheduler.class);

        when(player1.getScheduler()).thenReturn(playerScheduler);
        when(phantom.getScheduler()).thenReturn(phantomScheduler);
        when(player1.getNearbyEntities(48.0, 48.0, 48.0)).thenReturn(java.util.List.of(phantom));
        when(player2.getWorld()).thenReturn(mock(org.bukkit.World.class));

        when(playerScheduler.run(eq(plugin), any(), any())).thenAnswer(inv -> {
            @SuppressWarnings("unchecked")
            Consumer<ScheduledTask> consumer = inv.getArgument(1);
            consumer.accept(mock(ScheduledTask.class));
            return mock(ScheduledTask.class);
        });
        when(phantomScheduler.run(eq(plugin), any(), any())).thenAnswer(inv -> {
            @SuppressWarnings("unchecked")
            Consumer<ScheduledTask> consumer = inv.getArgument(1);
            consumer.accept(mock(ScheduledTask.class));
            return mock(ScheduledTask.class);
        });

        try (MockedStatic<Bukkit> bukkit = mockBukkitForTwoPlayers()) {
            bukkit.when(() -> Bukkit.isOwnedByCurrentRegion(any(org.bukkit.entity.Entity.class))).thenReturn(false);
            setFoliaFlag(Boolean.TRUE);

            sleepManager.clearPhantomsForTest(world);

            verify(world, never()).getEntitiesByClass(org.bukkit.entity.Phantom.class);
            verify(playerScheduler).run(eq(plugin), any(), any());
            verify(phantomScheduler).run(eq(plugin), any(), any());
            verify(phantom).remove();
        } finally {
            setFoliaFlag(null);
        }
    }

    @Test
    void foliaSkipNightDispatchesGlobalWorldStateAndEntityEffects() throws Exception {
        lenient().when(plugin.isEnabled()).thenReturn(true);
        GlobalRegionScheduler globalScheduler = mock(GlobalRegionScheduler.class);
        EntityScheduler p1Scheduler = mock(EntityScheduler.class);
        EntityScheduler p2Scheduler = mock(EntityScheduler.class);

        when(player1.getScheduler()).thenReturn(p1Scheduler);
        when(player2.getScheduler()).thenReturn(p2Scheduler);
        when(configManager.getSkipType()).thenReturn("instant");
        when(configManager.isResetTime()).thenReturn(true);
        when(configManager.isClearWeather()).thenReturn(true);
        when(configManager.isResetWeather()).thenReturn(true);
        lenient().when(configManager.isClearThunder()).thenReturn(false);
        lenient().when(configManager.isPlaySounds()).thenReturn(false);
        lenient().when(configManager.isShowTitle()).thenReturn(false);
        lenient().when(configManager.isShowBossBar()).thenReturn(false);
        when(world.hasStorm()).thenReturn(true);

        when(globalScheduler.run(eq(plugin), any())).thenAnswer(inv -> {
            @SuppressWarnings("unchecked")
            Consumer<ScheduledTask> consumer = inv.getArgument(1);
            consumer.accept(mock(ScheduledTask.class));
            return mock(ScheduledTask.class);
        });
        when(p1Scheduler.run(eq(plugin), any(), any())).thenAnswer(inv -> {
            @SuppressWarnings("unchecked")
            Consumer<ScheduledTask> consumer = inv.getArgument(1);
            consumer.accept(mock(ScheduledTask.class));
            return mock(ScheduledTask.class);
        });
        when(p2Scheduler.run(eq(plugin), any(), any())).thenAnswer(inv -> {
            @SuppressWarnings("unchecked")
            Consumer<ScheduledTask> consumer = inv.getArgument(1);
            consumer.accept(mock(ScheduledTask.class));
            return mock(ScheduledTask.class);
        });

        try (MockedStatic<Bukkit> bukkit = mockBukkitForTwoPlayers()) {
            bukkit.when(Bukkit::getGlobalRegionScheduler).thenReturn(globalScheduler);
            bukkit.when(Bukkit::isGlobalTickThread).thenReturn(false);
            bukkit.when(() -> Bukkit.isOwnedByCurrentRegion(any(org.bukkit.entity.Entity.class))).thenReturn(false);
            setFoliaFlag(Boolean.TRUE);

            sleepManager.skipNightForTest(world);

            verify(globalScheduler).run(eq(plugin), any());
            verify(world).setStorm(false);
            verify(world).setTime(0L);
            verify(p1Scheduler).run(eq(plugin), any(), any());
            verify(p2Scheduler).run(eq(plugin), any(), any());
            verify(player1, atLeastOnce()).sendMessage(anyString());
            verify(player2, atLeastOnce()).sendMessage(anyString());
        } finally {
            setFoliaFlag(null);
        }
    }
}
