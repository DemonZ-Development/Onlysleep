package com.demonzdevelopment.onlysleep.fabric.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

final class ConfigFiles {

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();

    private ConfigFiles() {
    }

    static JsonObject loadWithDefaults(Path configDir, String fileName) {
        JsonObject defaults;
        String resource = "/onlysleep-defaults/" + fileName;
        try (InputStream in = ConfigFiles.class.getResourceAsStream(resource)) {
            if (in == null) {
                throw new IllegalStateException("Missing bundled default resource " + resource);
            }
            try (Reader reader = new InputStreamReader(in, StandardCharsets.UTF_8)) {
                defaults = GSON.fromJson(reader, JsonObject.class);
            }
        } catch (IOException e) {
            throw new IllegalStateException("Failed to read bundled default resource " + resource, e);
        }

        Path target = configDir.resolve(fileName);
        JsonObject user = new JsonObject();
        if (Files.exists(target)) {
            try (Reader reader = Files.newBufferedReader(target, StandardCharsets.UTF_8)) {
                JsonElement parsed = GSON.fromJson(reader, JsonElement.class);
                if (parsed != null && parsed.isJsonObject()) {
                    user = parsed.getAsJsonObject();
                }
            } catch (Exception e) {
                user = new JsonObject();
            }
        }

        JsonObject merged = merge(defaults, user);

        try (Writer writer = Files.newBufferedWriter(target, StandardCharsets.UTF_8)) {
            GSON.toJson(merged, writer);
        } catch (IOException ignored) {
        }

        return merged;
    }

    static void write(Path target, JsonObject json) {
        try (Writer writer = Files.newBufferedWriter(target, StandardCharsets.UTF_8)) {
            GSON.toJson(json, writer);
        } catch (IOException e) {
            throw new IllegalStateException("Failed to save " + target.getFileName(), e);
        }
    }

    private static JsonObject merge(JsonObject defaults, JsonObject user) {
        JsonObject out = defaults.deepCopy();
        for (Map.Entry<String, JsonElement> entry : user.entrySet()) {
            JsonElement replacement = entry.getValue();
            JsonElement current = out.get(entry.getKey());
            if (replacement != null && replacement.isJsonObject()
                    && current != null && current.isJsonObject()) {
                out.add(entry.getKey(), merge(current.getAsJsonObject(), replacement.getAsJsonObject()));
            } else if (replacement != null) {
                out.add(entry.getKey(), replacement.deepCopy());
            }
        }
        return out;
    }
}
