package com.jellypudding.offlineclient.gui;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.jellypudding.offlineclient.OfflineClient;
import com.jellypudding.offlineclient.module.Module;
import com.jellypudding.offlineclient.setting.Defaults;
import com.jellypudding.offlineclient.setting.BoolSetting;
import com.jellypudding.offlineclient.setting.EnumSetting;
import com.jellypudding.offlineclient.setting.NumberSetting;
import com.jellypudding.offlineclient.setting.Setting;
import com.jellypudding.offlineclient.setting.TextSetting;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

final class ProfilePreview {
    private final String name;
    private final Map<Setting<?>, JsonElement> changes = new LinkedHashMap<>();
    private final List<String> lines = new ArrayList<>();

    ProfilePreview(String name) {
        this.name = name;
        JsonObject modules = OfflineClient.INSTANCE.getConfigManager().profiles().settingsForPreview(name);
        if (modules == null) {
            throw new IllegalArgumentException("Unavailable profile");
        }
        for (Module module : OfflineClient.INSTANCE.getModuleManager().getAll()) {
            JsonObject saved = modules.getAsJsonObject(module.getName());
            if (saved == null || !saved.has("settings")) {
                continue;
            }
            include(module, saved.getAsJsonObject("settings"));
        }
    }

    ProfilePreview(Module module, JsonObject preset) {
        name = module.getName() + " preset";
        include(module, preset);
    }

    static JsonObject snapshot(Module module) {
        JsonObject saved = new JsonObject();
        for (Setting<?> row : SettingsCopy.held(SettingBlock.of(module))) {
            if (!(row instanceof TextSetting)) {
                saved.add(row.getName(), row.toJson().deepCopy());
            }
        }
        return saved;
    }

    private void include(Module module, JsonObject values) {
        for (Setting<?> row : SettingsCopy.held(SettingBlock.of(module))) {
            JsonElement next = values.get(row.getName());
            if (next == null || row instanceof TextSetting || row.toJson().equals(next)) {
                continue;
            }
            validate(row, next);
            String label = module.getName() + " / " + row.getName();
            if (next.isJsonPrimitive() && (next.getAsJsonPrimitive().isNumber() || next.getAsJsonPrimitive().isBoolean())) {
                label += "   " + row.getValueString() + " -> " + next.getAsString();
            }
            lines.add(label);
            changes.put(row, next);
        }
    }

    private static void validate(Setting<?> row, JsonElement value) {
        boolean valid = switch (row) {
            case BoolSetting b -> value.isJsonPrimitive() && value.getAsJsonPrimitive().isBoolean();
            case NumberSetting n -> value.isJsonPrimitive() && value.getAsJsonPrimitive().isNumber()
                && Double.isFinite(value.getAsDouble()) && value.getAsDouble() >= n.getHardMin()
                && value.getAsDouble() <= n.getHardMax();
            case EnumSetting<?> e -> value.isJsonPrimitive() && value.getAsJsonPrimitive().isString()
                && java.util.Arrays.stream(e.getValue().getDeclaringClass().getEnumConstants())
                    .anyMatch(option -> option.name().equals(value.getAsString()));
            default -> true;
        };
        if (!valid) {
            throw new IllegalArgumentException("Invalid profile setting");
        }
    }

    List<String> lines() {
        return lines;
    }

    Defaults.Change apply() {
        Map<Setting<?>, JsonElement> previous = new LinkedHashMap<>();
        changes.keySet().forEach(row -> previous.put(row, row.toJson().deepCopy()));
        return Defaults.reset(() -> name, changes.keySet(), () -> {
            try {
                changes.forEach((row, value) -> {
                    if (!SettingsCopy.take(row, value)) {
                        throw new IllegalArgumentException("Invalid profile setting");
                    }
                });
            } catch (RuntimeException failure) {
                previous.forEach(Setting::fromJson);
                throw failure;
            }
        });
    }
}
