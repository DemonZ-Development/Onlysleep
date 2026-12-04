package com.demonzdevelopment.onlysleep.fabric.config;

import com.demonzdevelopment.onlysleep.fabric.util.LegacyText;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FabricConfigManagerTest {

    @Test
    void loadsBundledDefaultsAndPersistsNewOptions(@TempDir Path dir) {
        FabricConfigManager manager = new FabricConfigManager(dir);
        manager.load();

        assertEquals(0, manager.getSleepPercentage());
        assertEquals(0, manager.getSkipCooldownSeconds());
        assertTrue(manager.isActionBarSleeperOnly());

        assertEquals("Message not found: sleep.not-required",
            LegacyText.of(manager.getMessage("sleep.not-required").getString()).getString());
        assertTrue(manager.getMessage("sleep.cooldown", Map.of("seconds", "15")).getString().contains("15s"));
        assertTrue(manager.getMessage("command.skip-success", Map.of("world", "minecraft:overworld")).getString().contains("minecraft:overworld"));
        assertTrue(manager.getMessage("help.skip", Map.of("cmd", "os")).getString().contains("/os skip"));
        assertFalse(manager.getRawMessage("boss-bar.title", Map.of("player", "Alex")).getString().isEmpty());

        manager.setSkipCooldownSeconds(45);
        manager.setValue("ui.action-bar.sleeper-only", false);

        FabricConfigManager reloaded = new FabricConfigManager(dir);
        reloaded.load();
        assertEquals(45, reloaded.getSkipCooldownSeconds());
        assertFalse(reloaded.isActionBarSleeperOnly());
    }
}
