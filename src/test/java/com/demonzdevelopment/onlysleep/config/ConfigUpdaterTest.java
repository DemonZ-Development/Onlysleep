package com.demonzdevelopment.onlysleep.config;

import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.ByteArrayInputStream;
import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ConfigUpdaterTest {

    private JavaPlugin plugin;

    @BeforeEach
    void setUp() {
        plugin = mock(JavaPlugin.class, RETURNS_DEEP_STUBS);
    }

    @Test
    void update_SavesDefaultResource_WhenFileDoesNotExist() {
        File destination = new File("nonexistent_test_file.yml");
        destination.deleteOnExit();

        ConfigUpdater.update(plugin, "config.yml", destination);

        verify(plugin, times(1)).saveResource("config.yml", false);
    }

    @Test
    void update_MergesNewKeys_AndPreservesCommentsAndUserValues(@TempDir Path tempDir) throws Exception {
        File destination = tempDir.resolve("config.yml").toFile();

        List<String> userLines = List.of(
            "# Custom Header Comment",
            "sleep-percentage: 75 # User custom percentage",
            "skip-delay-ticks: 20",
            "# Nested structures",
            "afk-detection:",
            "  use-essentials: false",
            "  time-seconds: 150",
            "disabled-worlds:",
            "- custom_world"
        );
        Files.write(destination.toPath(), userLines, StandardCharsets.UTF_8);

        String defaultJarContent =
            "# Default Config Header\n" +
            "sleep-percentage: 50\n" +
            "skip-delay-ticks: 60\n" +
            "# A brand new key added in the update!\n" +
            "brand-new-setting: true\n" +
            "afk-detection:\n" +
            "  use-essentials: true\n" +
            "  use-cmi: true\n" +
            "  time-seconds: 300\n" +
            "disabled-worlds: []\n";

        when(plugin.getResource("config.yml")).thenReturn(new ByteArrayInputStream(defaultJarContent.getBytes(StandardCharsets.UTF_8)));

        ConfigUpdater.update(plugin, "config.yml", destination);

        List<String> updatedLines = Files.readAllLines(destination.toPath(), StandardCharsets.UTF_8);

        boolean foundComment = false;
        boolean foundNewSetting = false;
        boolean foundUserValue = false;
        boolean foundNestedNewSetting = false;

        for (String line : updatedLines) {
            if (line.contains("# A brand new key added in the update!")) {
                foundComment = true;
            }
            if (line.contains("brand-new-setting: true")) {
                foundNewSetting = true;
            }
            if (line.contains("sleep-percentage: 75")) {
                foundUserValue = true;
            }
            if (line.contains("use-cmi: true")) {
                foundNestedNewSetting = true;
            }
        }

        assertTrue(foundComment, "Should contain the new comments from the jar resource");
        assertTrue(foundNewSetting, "Should merge new config keys with default values");
        assertTrue(foundUserValue, "Should preserve the user's customized values");
        assertTrue(foundNestedNewSetting, "Should merge new nested keys (like afk-detection.use-cmi)");

        FileConfiguration resultConfig = YamlConfiguration.loadConfiguration(destination);
        assertEquals(75, resultConfig.getInt("sleep-percentage"));
        assertEquals(20, resultConfig.getInt("skip-delay-ticks"));
        assertTrue(resultConfig.getBoolean("brand-new-setting"));
        assertFalse(resultConfig.getBoolean("afk-detection.use-essentials"));
        assertTrue(resultConfig.getBoolean("afk-detection.use-cmi"));
        assertEquals(150, resultConfig.getInt("afk-detection.time-seconds"));
        assertEquals(List.of("custom_world"), resultConfig.getStringList("disabled-worlds"));
    }

    @Test
    void update_MergesBundled150DefaultsOntoExistingConfigs(@TempDir Path tempDir) throws Exception {
        File configFile = tempDir.resolve("config.yml").toFile();
        Files.writeString(configFile.toPath(), "sleep-percentage: 25\nui:\n  action-bar:\n    enabled: false\n", StandardCharsets.UTF_8);

        try (var configStream = Files.newInputStream(Path.of("src/main/resources/config.yml"))) {
            when(plugin.getResource("config.yml")).thenReturn(configStream);
            ConfigUpdater.update(plugin, "config.yml", configFile);
        }

        FileConfiguration mergedConfig = YamlConfiguration.loadConfiguration(configFile);
        assertEquals(25, mergedConfig.getInt("sleep-percentage"));
        assertFalse(mergedConfig.getBoolean("ui.action-bar.enabled"));
        assertTrue(mergedConfig.getBoolean("ui.action-bar.sleeper-only"));
        assertEquals(0, mergedConfig.getInt("skip-cooldown-seconds"));

        File messagesFile = tempDir.resolve("messages.yml").toFile();
        Files.writeString(messagesFile.toPath(), "prefix: \"&b[Sleep] \"\n", StandardCharsets.UTF_8);

        try (var msgStream = Files.newInputStream(Path.of("src/main/resources/messages.yml"))) {
            when(plugin.getResource("messages.yml")).thenReturn(msgStream);
            ConfigUpdater.update(plugin, "messages.yml", messagesFile);
        }

        FileConfiguration mergedMessages = YamlConfiguration.loadConfiguration(messagesFile);
        assertEquals("&b[Sleep] ", mergedMessages.getString("prefix"));
        assertNotNull(mergedMessages.getString("sleep.cooldown"));
        assertNotNull(mergedMessages.getString("command.skip-success"));
        assertNotNull(mergedMessages.getString("help.skip"));
        assertNull(mergedMessages.getString("sleep.not-safe"));
        assertNull(mergedMessages.getString("sleep.not-required"));
    }
}
