package com.demonzdevelopment.onlysleep.manager;

import com.demonzdevelopment.onlysleep.util.PlatformAdapter;
import io.papermc.paper.threadedregions.scheduler.GlobalRegionScheduler;
import io.papermc.paper.threadedregions.scheduler.ScheduledTask;
import org.bukkit.Bukkit;
import org.bukkit.World;
import org.junit.jupiter.api.Test;
import org.mockito.Answers;
import org.mockito.MockedStatic;

import java.lang.reflect.Field;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Consumer;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.*;

class SleepManagerGameruleTest extends SleepManagerTestSupport {

    @Test
    void applyGamerules_SetsGameruleAbove100_WhenManageEnabled() {
        when(configManager.isManageGamerule()).thenReturn(true);
        when(configManager.isWorldEnabled("world")).thenReturn(true);
        when(gameruleAccess.get(world)).thenReturn(50);

        try (MockedStatic<Bukkit> bukkit = mockStatic(Bukkit.class)) {
            bukkit.when(Bukkit::getWorlds).thenReturn(java.util.Collections.singletonList(world));

            sleepManager.applyGamerules();

            verify(gameruleAccess).set(world, 101);
        }
    }

    @Test
    void applyGamerule_DoesNotUseLegacyStringApi() {
        World modernWorld = mock(World.class, invocation -> {
            if (invocation.getMethod().getName().equals("getName")) {
                return "world";
            }
            if (invocation.getMethod().getName().equals("getGameRuleValue")) {
                Object rule = invocation.getArgument(0);
                if (rule instanceof String) {
                    throw new IllegalArgumentException("Unknown gamerule: " + rule);
                }
            }
            if (invocation.getMethod().getName().equals("setGameRuleValue")) {
                Object rule = invocation.getArgument(0);
                if (rule instanceof String) {
                    throw new IllegalArgumentException("Unknown gamerule: " + rule);
                }
            }
            return Answers.RETURNS_DEFAULTS.answer(invocation);
        });
        when(configManager.isManageGamerule()).thenReturn(true);
        when(configManager.isWorldEnabled("world")).thenReturn(true);
        when(gameruleAccess.get(modernWorld)).thenReturn(50);

        assertDoesNotThrow(() -> sleepManager.applyGamerule(modernWorld));

        verify(gameruleAccess).set(modernWorld, 101);
    }

    @Test
    void applyGamerules_DoesNothing_WhenManageDisabled() {
        when(configManager.isManageGamerule()).thenReturn(false);

        try (MockedStatic<Bukkit> bukkit = mockStatic(Bukkit.class)) {
            bukkit.when(Bukkit::getWorlds).thenReturn(java.util.Collections.singletonList(world));
            sleepManager.applyGamerules();

            verify(gameruleAccess, never()).set(any(), anyInt());
        }
    }

    @Test
    void applyGamerules_SkipsDisabledWorlds() {
        when(configManager.isManageGamerule()).thenReturn(true);
        when(configManager.isWorldEnabled("world")).thenReturn(false);

        try (MockedStatic<Bukkit> bukkit = mockStatic(Bukkit.class)) {
            bukkit.when(Bukkit::getWorlds).thenReturn(java.util.Collections.singletonList(world));

            sleepManager.applyGamerules();

            verify(gameruleAccess, never()).set(any(), anyInt());
        }
    }

    @Test
    void restoreGamerules_RestoresOriginalValue() {
        when(configManager.isManageGamerule()).thenReturn(true);
        when(configManager.isWorldEnabled("world")).thenReturn(true);
        when(gameruleAccess.get(world)).thenReturn(50);

        try (MockedStatic<Bukkit> bukkit = mockStatic(Bukkit.class)) {
            bukkit.when(Bukkit::getWorlds).thenReturn(java.util.Collections.singletonList(world));

            sleepManager.applyGamerules();
            sleepManager.restoreGamerules();

            verify(gameruleAccess).set(world, 50);
        }
    }

    @Test
    void applyGamerules_OnReload_PreservesOriginalValue() {
        when(configManager.isManageGamerule()).thenReturn(true);
        when(configManager.isWorldEnabled("world")).thenReturn(true);
        when(gameruleAccess.get(world)).thenReturn(50);

        try (MockedStatic<Bukkit> bukkit = mockStatic(Bukkit.class)) {
            bukkit.when(Bukkit::getWorlds).thenReturn(java.util.Collections.singletonList(world));

            sleepManager.applyGamerules();
            sleepManager.applyGamerules();
            sleepManager.restoreGamerules();

            verify(gameruleAccess, times(1)).set(world, 50);
        }
    }

    @Test
    void applyGamerules_OnReload_RestoresValueWhenManagementDisabled() {
        AtomicBoolean manageGamerule = new AtomicBoolean(true);
        when(configManager.isManageGamerule()).thenAnswer(invocation -> manageGamerule.get());
        when(configManager.isWorldEnabled("world")).thenReturn(true);
        when(gameruleAccess.get(world)).thenReturn(50);

        try (MockedStatic<Bukkit> bukkit = mockStatic(Bukkit.class)) {
            bukkit.when(Bukkit::getWorlds).thenReturn(java.util.Collections.singletonList(world));

            sleepManager.applyGamerules();
            manageGamerule.set(false);
            sleepManager.applyGamerules();

            verify(gameruleAccess).set(world, 101);
            verify(gameruleAccess).set(world, 50);
        }
    }

    @Test
    void applyGamerules_OnReload_RestoresValueWhenWorldBecomesDisabled() {
        AtomicBoolean worldEnabled = new AtomicBoolean(true);
        when(configManager.isManageGamerule()).thenReturn(true);
        when(configManager.isWorldEnabled("world")).thenAnswer(invocation -> worldEnabled.get());
        when(gameruleAccess.get(world)).thenReturn(50);

        try (MockedStatic<Bukkit> bukkit = mockStatic(Bukkit.class)) {
            bukkit.when(Bukkit::getWorlds).thenReturn(java.util.Collections.singletonList(world));

            sleepManager.applyGamerules();
            worldEnabled.set(false);
            sleepManager.applyGamerules();

            verify(gameruleAccess).set(world, 101);
            verify(gameruleAccess).set(world, 50);
        }
    }

    @Test
    void applyGamerule_AppliesOverrideToNewlyLoadedWorld() {
        when(configManager.isManageGamerule()).thenReturn(true);
        when(configManager.isWorldEnabled("world")).thenReturn(true);
        when(gameruleAccess.get(world)).thenReturn(25);

        sleepManager.applyGamerule(world);

        verify(gameruleAccess).set(world, 101);
        sleepManager.restoreGamerules();
        verify(gameruleAccess).set(world, 25);
    }

    @Test
    void cleanupWorld_RestoresGameruleBeforeDroppingWorldState() {
        when(configManager.isManageGamerule()).thenReturn(true);
        when(configManager.isWorldEnabled("world")).thenReturn(true);
        when(gameruleAccess.get(world)).thenReturn(75);

        sleepManager.applyGamerule(world);
        sleepManager.cleanupWorld(world);

        verify(gameruleAccess).set(world, 75);
    }

    @Test
    void foliaApplyAndRestoreGamerulesMarshalToGlobalScheduler() throws Exception {
        when(plugin.isEnabled()).thenReturn(true);
        GlobalRegionScheduler globalScheduler = mock(GlobalRegionScheduler.class);
        when(globalScheduler.run(eq(plugin), any())).thenAnswer(inv -> {
            @SuppressWarnings("unchecked")
            Consumer<ScheduledTask> consumer = inv.getArgument(1);
            consumer.accept(mock(ScheduledTask.class));
            return mock(ScheduledTask.class);
        });
        when(configManager.isManageGamerule()).thenReturn(true);
        when(configManager.isWorldEnabled("world")).thenReturn(true);
        when(gameruleAccess.get(world)).thenReturn(60);

        Field foliaField = PlatformAdapter.class.getDeclaredField("folia");
        foliaField.setAccessible(true);
        Field platformField = PlatformAdapter.class.getDeclaredField("platform");
        platformField.setAccessible(true);

        try (MockedStatic<Bukkit> bukkit = mockStatic(Bukkit.class)) {
            bukkit.when(Bukkit::getGlobalRegionScheduler).thenReturn(globalScheduler);
            bukkit.when(Bukkit::getWorlds).thenReturn(java.util.Collections.singletonList(world));
            bukkit.when(Bukkit::isGlobalTickThread).thenReturn(false);
            foliaField.set(null, Boolean.TRUE);
            platformField.set(null, null);

            sleepManager.applyGamerules();
            verify(gameruleAccess).set(world, 101);

            sleepManager.restoreGamerules();
            verify(gameruleAccess).set(world, 60);
            verify(globalScheduler, times(2)).run(eq(plugin), any());
        } finally {
            foliaField.set(null, null);
            platformField.set(null, null);
        }
    }

    @Test
    void foliaRestoreGamerulesSkipsOffGlobalRegionWhenPluginDisabledAndRestoresOnGlobalTickThread() throws Exception {
        GlobalRegionScheduler globalScheduler = mock(GlobalRegionScheduler.class);
        when(globalScheduler.run(eq(plugin), any())).thenAnswer(inv -> {
            @SuppressWarnings("unchecked")
            Consumer<ScheduledTask> consumer = inv.getArgument(1);
            consumer.accept(mock(ScheduledTask.class));
            return mock(ScheduledTask.class);
        });
        when(configManager.isManageGamerule()).thenReturn(true);
        when(configManager.isWorldEnabled("world")).thenReturn(true);
        when(gameruleAccess.get(world)).thenReturn(60);

        Field foliaField = PlatformAdapter.class.getDeclaredField("folia");
        foliaField.setAccessible(true);
        Field platformField = PlatformAdapter.class.getDeclaredField("platform");
        platformField.setAccessible(true);

        try (MockedStatic<Bukkit> bukkit = mockStatic(Bukkit.class)) {
            bukkit.when(Bukkit::getGlobalRegionScheduler).thenReturn(globalScheduler);
            bukkit.when(Bukkit::getWorlds).thenReturn(java.util.Collections.singletonList(world));
            bukkit.when(Bukkit::isGlobalTickThread).thenReturn(false);
            foliaField.set(null, Boolean.TRUE);
            platformField.set(null, null);

            when(plugin.isEnabled()).thenReturn(true);
            sleepManager.applyGamerules();
            verify(gameruleAccess).set(world, 101);

            when(plugin.isEnabled()).thenReturn(false);
            sleepManager.restoreGamerules();
            verify(gameruleAccess, never()).set(world, 60);

            when(plugin.isEnabled()).thenReturn(true);
            sleepManager.applyGamerules();
            bukkit.when(Bukkit::isGlobalTickThread).thenReturn(true);
            lenient().when(plugin.isEnabled()).thenReturn(false);
            sleepManager.restoreGamerules();
            verify(gameruleAccess).set(world, 60);
            verify(globalScheduler, times(2)).run(eq(plugin), any());
        } finally {
            foliaField.set(null, null);
            platformField.set(null, null);
        }
    }
}
