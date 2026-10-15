package com.demonzdevelopment.onlysleep.fabric.config;

import com.demonzdevelopment.onlysleep.fabric.util.LegacyText;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import net.minecraft.network.chat.MutableComponent;

import java.util.Map;

final class Messages {

    private JsonObject root = new JsonObject();

    void load(JsonObject root) {
        this.root = root;
    }

    private JsonElement get(String path) {
        String[] parts = path.split("\\.");
        JsonElement current = root;
        for (String part : parts) {
            if (current == null || !current.isJsonObject()) return null;
            current = current.getAsJsonObject().get(part);
        }
        return current;
    }

    MutableComponent getMessage(String path, Map<String, String> placeholders) {
        JsonElement element = get(path);
        String raw = element != null && element.isJsonPrimitive() ? element.getAsString() : "";
        if (raw.isEmpty()) {
            return LegacyText.of("\u00a7cMessage not found: " + path);
        }

        String prefix = "\u00a78[\u00a7bOnlysleep\u00a78] \u00a7r";
        JsonElement prefixEl = get("prefix");
        if (prefixEl != null && prefixEl.isJsonPrimitive()) {
            prefix = prefixEl.getAsString();
        }

        String result = prefix + translateAmp(raw);
        for (Map.Entry<String, String> entry : placeholders.entrySet()) {
            result = result.replace("%" + entry.getKey() + "%", entry.getValue());
        }
        return LegacyText.of(result);
    }

    MutableComponent getRawMessage(String path, Map<String, String> placeholders) {
        JsonElement element = get(path);
        String raw = element != null && element.isJsonPrimitive() ? element.getAsString() : "";
        if (raw.isEmpty()) {
            return LegacyText.of("\u00a7cMessage not found: " + path);
        }

        String result = translateAmp(raw);
        for (Map.Entry<String, String> entry : placeholders.entrySet()) {
            result = result.replace("%" + entry.getKey() + "%", entry.getValue());
        }
        return LegacyText.of(result);
    }

    private static String translateAmp(String input) {
        StringBuilder sb = new StringBuilder(input);
        for (int i = 0; i < sb.length() - 1; i++) {
            if (sb.charAt(i) == '&') {
                char code = Character.toLowerCase(sb.charAt(i + 1));
                if ("0123456789abcdefklmnor".indexOf(code) >= 0) {
                    sb.setCharAt(i, '\u00a7');
                }
            }
        }
        return sb.toString();
    }
}
