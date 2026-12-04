package com.demonzdevelopment.onlysleep.manager;

import org.bukkit.Bukkit;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;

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
}
