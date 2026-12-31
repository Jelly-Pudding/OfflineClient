package com.jellypudding.offlineclient.config;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.function.Consumer;

public final class LocalPreferences {
    private static final class Holder {
        private static final LocalPreferences INSTANCE = new LocalPreferences(DataFiles.path("customization.json"));
    }

    private final Path file;
    private JsonObject root;

    LocalPreferences(Path file) {
        this.file = file;
        if (Files.notExists(file)) {
            root = new JsonObject();
            root.addProperty("version", 1);
        } else {
            root = DataFiles.readJson(file, LocalPreferences::decode).orElse(null);
        }
    }

    public static LocalPreferences get() {
        return Holder.INSTANCE;
    }

    private static JsonObject decode(JsonElement saved) {
        JsonObject json = saved.getAsJsonObject();
        if (!json.has("version") || !"1".equals(json.get("version").getAsString())) {
            return null;
        }
        for (String section : new String[]{"accounts", "pins", "view", "presets"}) {
            if (json.has(section) && !json.get(section).isJsonObject()) {
                return null;
            }
        }
        return json;
    }

    public boolean writable() {
        return root != null;
    }

    public String text(String section, String key, String fallback) {
        JsonObject entries = root == null ? null : root.getAsJsonObject(section);
        JsonElement value = entries == null ? null : entries.get(key);
        return value != null && value.isJsonPrimitive() ? value.getAsString() : fallback;
    }

    public JsonObject preset(String key) {
        JsonObject saved = root == null ? null : root.getAsJsonObject("presets");
        JsonElement data = saved == null ? null : saved.get(key);
        return data != null && data.isJsonObject() ? data.getAsJsonObject().deepCopy() : null;
    }

    public boolean flag(String section, String key) {
        return "true".equals(text(section, key, ""));
    }

    public boolean put(String section, String key, String value) {
        return update(section, data -> {
            if (value == null || value.isEmpty()) {
                data.remove(key);
            } else {
                data.addProperty(key, value);
            }
        });
    }

    public boolean toggle(String section, String key) {
        return put(section, key, flag(section, key) ? null : "true");
    }

    public boolean update(String section, Consumer<JsonObject> edit) {
        if (root == null) {
            return false;
        }
        JsonObject next = root.deepCopy();
        if (!next.has(section)) {
            next.add(section, new JsonObject());
        }
        edit.accept(next.getAsJsonObject(section));
        if (Files.exists(file) && !DataFiles.writeJson(file.resolveSibling("customization.previous.json"), root)) {
            return false;
        }
        if (!DataFiles.writeJson(file, next)) {
            return false;
        }
        root = next;
        return true;
    }
}
