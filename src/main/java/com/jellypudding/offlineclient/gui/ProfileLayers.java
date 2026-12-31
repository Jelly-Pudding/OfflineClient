package com.jellypudding.offlineclient.gui;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.jellypudding.offlineclient.OfflineClient;
import com.jellypudding.offlineclient.config.LocalPreferences;
import com.jellypudding.offlineclient.config.NameStore;
import com.jellypudding.offlineclient.setting.Setting;
import com.jellypudding.offlineclient.setting.TextSetting;
import com.jellypudding.offlineclient.util.ServerInfo;

// Read once per visit. Looking at a profile must never trigger the normal on-join loader.
final class ProfileLayers {
    private final JsonObject account;
    private final JsonObject server;

    ProfileLayers(JsonObject account, JsonObject server) {
        this.account = account;
        this.server = server;
    }

    static ProfileLayers current() {
        var profiles = OfflineClient.INSTANCE.getConfigManager().profiles();
        String key = AccountsScreen.accountKey(NameStore.ownName());
        String linked = LocalPreferences.get().text("accounts", key + "/profile", "");
        String joined = OfflineClient.MC.player == null ? null : profiles.joinProfile(ServerInfo.key());
        return new ProfileLayers(read(linked), read(joined));
    }

    private static JsonObject read(String name) {
        if (name == null || name.isEmpty()) {
            return null;
        }
        try {
            return OfflineClient.INSTANCE.getConfigManager().profiles().settingsForPreview(name);
        } catch (RuntimeException invalid) {
            return null;
        }
    }

    private static JsonObject settings(JsonObject layer, String module) {
        if (layer != null && layer.get(module) instanceof JsonObject entry
            && entry.get("settings") instanceof JsonObject settings) {
            return settings;
        }
        return new JsonObject();
    }

    JsonObject inherited(SettingCatalog.Row row) {
        if (account == null && server == null) {
            return new JsonObject();
        }
        String module = row.module().getName();
        JsonObject base = settings(account, module);
        JsonObject world = settings(server, module);
        JsonObject values = new JsonObject();
        for (Setting<?> field : row.family()) {
            String name = field.getName();
            JsonElement next = world.has(name) ? world.get(name) : base.get(name);
            if (next != null && SettingsCopy.held(field) && !(field instanceof TextSetting)) {
                values.add(name, next);
            }
        }
        return values;
    }

    String source(SettingCatalog.Row row, JsonObject values) {
        if (row.setting() == null || !values.has(row.title())) {
            return "";
        }
        String layer = settings(server, row.module().getName()).has(row.title()) ? "server" : "account";
        return row.setting().toJson().equals(values.get(row.title())) ? "Matches " + layer : "Overrides " + layer;
    }
}
