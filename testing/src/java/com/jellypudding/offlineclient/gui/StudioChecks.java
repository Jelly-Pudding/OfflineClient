package com.jellypudding.offlineclient.gui;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.jellypudding.offlineclient.OfflineClient;
import com.jellypudding.offlineclient.config.ConfigManager;
import com.jellypudding.offlineclient.module.Module;
import com.jellypudding.offlineclient.rig.core.Rig;
import com.jellypudding.offlineclient.setting.BoolSetting;
import com.jellypudding.offlineclient.setting.Defaults;
import com.jellypudding.offlineclient.setting.EnumSetting;
import com.jellypudding.offlineclient.setting.NumberSetting;
import com.jellypudding.offlineclient.setting.Setting;
import com.jellypudding.offlineclient.setting.TextSetting;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public final class StudioChecks {
    private StudioChecks() {}

    public static void profiles(Rig rig) {
        rig.act(mc -> {
            var client = OfflineClient.INSTANCE;
            var profiles = client.getConfigManager().profiles();
            Module module = client.getModuleManager().get("AutoDoors");
            var cooldown = (NumberSetting) module.getSetting("Click cooldown");
            double initial = cooldown.getValue();
            boolean enabled = module.isEnabled();
            String name = "RigCustomization";
            rig.expect(!profiles.exists(name), "Test profile exists");
            try {
                cooldown.setValue(27.0);
                profiles.save(name, Set.of(ConfigManager.Part.SETTINGS));
                cooldown.setValue(initial);
                var account = profiles.settingsForPreview(name);
                var server = new JsonObject();
                var saved = new JsonObject();
                var fields = new JsonObject();
                fields.addProperty("Click cooldown", 1);
                saved.add("settings", fields);
                server.add(module.getName(), saved);
                var layers = new ProfileLayers(account, server);
                var heading = new SettingCatalog(List.of(module)).modules().getFirst();
                var inherited = layers.inherited(heading);
                rig.expect(inherited.get("Click cooldown").getAsInt() == 1, "Server setting lost precedence");
                rig.expect(inherited.has("Look ahead"), "Sparse server profile erased account settings");
                rig.expect(!inherited.has("Bind"), "Profile inherited a key");
                ProfilePreview preview = new ProfilePreview(name);
                rig.expect(cooldown.getValue() == initial && !preview.lines().isEmpty(), "Preview changed settings");
                Defaults.Change change = preview.apply();
                rig.expect(cooldown.getInt() == 27 && enabled == module.isEnabled(), "Profile scope mismatch");
                Defaults.undo(change);
                rig.expect(cooldown.getValue() == initial, "Profile undo failed");
                for (int ticks : new int[]{0, 1, 100}) {
                    cooldown.setValue((double) ticks);
                    var preset = ProfilePreview.snapshot(module);
                    cooldown.setValue(initial);
                    Defaults.Change applied = new ProfilePreview(module, preset).apply();
                    rig.expect(cooldown.getInt() == ticks, "Delay round trip failed");
                    Defaults.undo(applied);
                }
                var invalid = ProfilePreview.snapshot(module);
                invalid.addProperty("Click cooldown", 31);
                invalid.addProperty("Look ahead", "broken");
                boolean rejected = false;
                try {
                    new ProfilePreview(module, invalid).apply();
                } catch (IllegalArgumentException expected) {
                    rejected = true;
                }
                rig.expect(rejected && cooldown.getValue() == initial, "Invalid profile was partially applied");
            } finally {
                cooldown.setValue(initial);
                profiles.delete(name);
            }
        });
    }

    public static void catalog(Rig rig) {
        var report = rig.ask(mc -> inspect(rig));
        try {
            Files.write(rig.results().out().resolve("customization.tsv"), report);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        rig.note("Module registrations checked: " + (report.size() - 1));
    }

    private static List<String> inspect(Rig rig) {
        List<Module> modules = OfflineClient.INSTANCE.getModuleManager().getAll();
        var catalog = new SettingCatalog(modules);
        var rows = catalog.find(SettingCatalog.Filter.ALL, "");
        Set<String> paths = new HashSet<>();
        for (var row : rows) {
            rig.expect(paths.add(row.key()), "Duplicate path " + row.key());
            Setting<?> field = row.setting();
            if (field != null) {
                rig.expect(!field.isInternal() && !(field instanceof TextSetting t && t.isSecret()),
                    "Private field in catalog");
            }
        }
        List<String> report = new ArrayList<>();
        report.add("class\tcategory\tmodule\tpublic fields\tinternal fields\tserialized\tvariant checks\tbind");
        for (Module module : modules) {
            String name = module.getName();
            boolean enabled = module.isEnabled();
            rig.expect(paths.contains(name + "/") && paths.contains(name + "/bind"), name + " missing in Studio");
            SettingBlock block = SettingBlock.of(module);
            var preset = ProfilePreview.snapshot(module);
            rig.expect(new ProfilePreview(module, preset).lines().isEmpty(), name + " unstable preset");
            rig.expect(!preset.has("Bind"), name + " saved module key in preset");
            if (module.isTogglable()) {
                boolean listed = module.isListed();
                var listing = (BoolSetting) module.getSetting("In module list");
                var bind = module.getKeybind().toJson().deepCopy();
                try {
                    listing.toggle();
                    var preview = new ProfilePreview(module, preset);
                    rig.expect(module.isListed() != listed && preview.lines().size() == 1, name + " preview");
                    var edit = preview.apply();
                    rig.expect(module.isListed() == listed && module.isEnabled() == enabled, name + " preset restore");
                    Defaults.undo(edit);
                    rig.expect(module.isListed() != listed, name + " preset undo");
                    listing.reset();
                    rig.expect(!listing.isChanged() && module.getKeybind().toJson().equals(bind), name + " reset");
                } finally {
                    listing.setValue(listed);
                }
            }
            int count = 0;
            int internal = 0;
            int variants = 0;
            for (Setting<?> field : block.settings()) {
                if (field.isInternal()) {
                    internal++;
                    continue;
                }
                if (field instanceof TextSetting t && t.isSecret()) {
                    continue;
                }
                rig.expect(paths.contains(name + "/field/" + field.getName()), "Missing " + name + " " + field.getName());
                Set<Setting<?>> seen = new HashSet<>();
                for (Setting<?> at = field; at != null; at = at.getParent()) {
                    rig.expect(seen.add(at), name + " parent cycle");
                }
                if (!field.saves()) continue;
                JsonElement before = field.toJson().deepCopy();
                try {
                    if (field.getClass() == BoolSetting.class && field instanceof BoolSetting toggle) {
                        toggle.toggle();
                        checkVariant(rig, field, block);
                        variants++;
                    } else if (field instanceof EnumSetting<?> choice) {
                        for (int i = 0; i < choice.count(); i++) {
                            choice.choose(i);
                            checkVariant(rig, field, block);
                            variants++;
                        }
                    } else if (field instanceof NumberSetting number) {
                        number.setValue(number.getSliderMax());
                        checkVariant(rig, field, block);
                        variants++;
                    }
                } finally {
                    field.fromJson(before);
                }
                rig.expect(field.toJson().equals(before), name + " did not restore " + field.getName());
                count++;
            }
            rig.expect(enabled == module.isEnabled(), name + " enabled state changed");
            report.add(module.getClass().getSimpleName() + "\t" + module.getCategory() + "\t" + name + "\t"
                + module.playerSettings().size() + "\t" + internal + "\t" + count + "\t" + variants + "\t"
                + (module.keySwitches() ? "switch" : "action"));
        }
        return report;
    }

    private static void checkVariant(Rig rig, Setting<?> setting, SettingBlock block) {
        JsonElement encoded = setting.toJson().deepCopy();
        setting.fromJson(encoded);
        rig.expect(encoded.equals(setting.toJson()), block.name() + " invalid " + setting.getName());
        for (Setting<?> candidate : block.settings()) {
            if (candidate.getParent() == setting) candidate.isVisible();
        }
    }
}
