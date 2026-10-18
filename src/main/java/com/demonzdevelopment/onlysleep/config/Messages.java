package com.demonzdevelopment.onlysleep.config;

import com.demonzdevelopment.onlysleep.util.LegacyText;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.util.Map;

final class Messages {

    private FileConfiguration messages;

    void load(File file) {
        this.messages = YamlConfiguration.loadConfiguration(file);
    }

    FileConfiguration raw() {
        return messages;
    }

    String getMessage(String path, Map<String, String> placeholders) {
        String message = messages.getString(path);
        if (message == null || message.isEmpty()) {
            return LegacyText.colorize("&cMessage not found: " + path);
        }

        String prefix = LegacyText.colorize(
            messages.getString("prefix", "&8[&bOnlysleep&8] &r"));
        String result = prefix + LegacyText.colorize(message);

        for (Map.Entry<String, String> entry : placeholders.entrySet()) {
            result = result.replace("%" + entry.getKey() + "%", entry.getValue());
        }

        return result;
    }

    String getRawMessage(String path) {
        String message = messages.getString(path);
        if (message == null) return "";
        return LegacyText.colorize(message);
    }

    String getRawMessage(String path, Map<String, String> placeholders) {
        String message = messages.getString(path);
        if (message == null) return "";
        String result = LegacyText.colorize(message);
        for (Map.Entry<String, String> entry : placeholders.entrySet()) {
            result = result.replace("%" + entry.getKey() + "%", entry.getValue());
        }
        return result;
    }
}
