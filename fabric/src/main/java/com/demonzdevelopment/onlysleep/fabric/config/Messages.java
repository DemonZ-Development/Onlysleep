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

        String result = prefix + raw;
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

        String result = raw;
        for (Map.Entry<String, String> entry : placeholders.entrySet()) {
            result = result.replace("%" + entry.getKey() + "%", entry.getValue());
        }
        return LegacyText.of(result);
    }
}
