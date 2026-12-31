package com.jellypudding.offlineclient.config;

import com.google.gson.JsonObject;
import com.jellypudding.offlineclient.rig.core.Rig;

import java.nio.file.Path;

public final class PreferencesChecks {
    private PreferencesChecks() {
    }

    public static void verify(Rig rig) {
        Path folder = rig.results().out().resolve("preferences");
        Path file = folder.resolve("customization.json");
        JsonObject root = new JsonObject();
        root.addProperty("version", 1);
        root.addProperty("unknown", 17);
        rig.expect(DataFiles.writeJson(file, root), "Could not write test preferences");
        var prefs = new LocalPreferences(file);
        String link = "offline/example/profile";
        rig.expect(prefs.put("accounts", link, "Creative"), "Could not assign the profile");
        rig.expect(prefs.toggle("pins", "Rotation/"), "Could not pin Rotation");
        var after = new LocalPreferences(file);
        rig.expect(after.flag("pins", "Rotation/") && "Creative".equals(after.text("accounts", link, "")),
            "Preferences lost on restart");
        rig.expect(ConfigManager.read(file).orElseThrow().get("unknown").getAsInt() == 17, "Unknown field lost");
        var backup = new LocalPreferences(folder.resolve("customization.previous.json"));
        rig.expect(!backup.flag("pins", "Rotation/") && "Creative".equals(backup.text("accounts", link, "")),
            "Backup did not hold previous values");
        root.addProperty("accounts", false);
        rig.expect(DataFiles.writeJson(file, root), "Could not write bad input");
        rig.expect(!new LocalPreferences(file).put("accounts", link, "test"), "Bad preferences accepted");
        rig.expect(ConfigManager.read(file).orElseThrow().equals(root), "Overwrote bad preferences");
    }
}
