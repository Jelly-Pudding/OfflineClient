package com.jellypudding.offlineclient.rig.suite;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.jellypudding.offlineclient.OfflineClient;
import com.jellypudding.offlineclient.config.ConfigManager;
import com.jellypudding.offlineclient.config.DataFiles;
import com.jellypudding.offlineclient.module.Module;
import com.jellypudding.offlineclient.rig.core.Case;
import com.jellypudding.offlineclient.rig.core.Rig;
import com.jellypudding.offlineclient.rig.core.RigFailure;
import com.jellypudding.offlineclient.rig.core.Stage;
import com.jellypudding.offlineclient.rig.duo.Duo;
import com.jellypudding.offlineclient.rig.suite.Tweaks.Tweak;
import com.jellypudding.offlineclient.setting.RegistryListSetting;
import com.jellypudding.offlineclient.setting.Setting;
import net.minecraft.resources.Identifier;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

// Every setting of every module is put through its values whilst the module is on. In single
// player a switch is flipped and a choice takes each of its options and a number goes to both
// ends of its slider. On the Paper server beside a second player the switches and the choices go
// round again and a kick fails the case. Nothing may throw or log a fault and every value must
// take. At the end every setting is changed and saved and loaded and must come back as saved and
// a save of an older version is read across.
public final class SettingsSuite implements Suite {

    private static final String NAME = "Settings";
    private static final String SURVIVAL = "survival";
    private static final String ALONE = "single player";
    private static final String SERVED = "server";
    private static final String ROUND_TRIP = "every setting survives a save and a load";
    private static final String OLD_SAVE = "an older save takes the chamber floors of StashFinder and a picked list"
        + " stays";
    private static final String FINDER = "StashFinder";
    private static final String SUPPORTS = "Ignored supports";
    private static final String PROFILE = "rigfloors";
    private static final String TUFF_BRICKS = "minecraft:tuff_bricks";
    private static final String BARREL = "minecraft:barrel";
    private static final int BEFORE_THE_FLOORS = 5;
    // Modules whose work it is to leave the world. Leaving is no fault of theirs.
    private static final Set<String> LEAVERS = Set.of("AutoLog");
    private static final int HELD_TICKS = 2;
    private static final int SERVED_TICKS = 4;
    private static final int MOST_TOLD = 6;

    @Override
    public String name() {
        return NAME;
    }

    @Override
    public void run(Rig rig) {
        List<Module> modules = rig.client().modules();
        List<Case> alone = cases(rig, modules, ALONE, null);
        List<Case> after = rig.wanted(NAME, List.of(Case.of(ROUND_TRIP, each -> roundTrip(each, modules)),
            Case.of(OLD_SAVE, SettingsSuite::oldSave)));
        if (!alone.isEmpty() || !after.isEmpty()) {
            Blanket.unwatched(rig, stage -> inSinglePlayer(rig, stage, alone, after));
        }
        Duo[] server = new Duo[1];
        List<Case> served = cases(rig, modules, SERVED, server);
        if (!served.isEmpty()) {
            Blanket.onServer(rig, NAME, served, server);
        }
    }

    private static List<Case> cases(Rig rig, List<Module> modules, String where, Duo[] server) {
        List<Case> cases = new ArrayList<>();
        for (Module module : modules) {
            String name = where + " " + module.getName();
            if (!rig.wants(NAME, name)) {
                continue;
            }
            String leftOut = SmokeSuite.leftOut(module.getName(), server != null);
            if (leftOut != null) {
                rig.skip(NAME, name, leftOut);
            } else if (server != null && !Duo.available()) {
                rig.skip(NAME, name, Duo.NO_SERVER);
            } else {
                cases.add(Case.of(name, each -> sweep(each, module, server == null ? null : server[0])));
            }
        }
        return cases;
    }

    // A sweep may leave the game mode changed. Every case starts in survival.
    private static void inSinglePlayer(Rig rig, Stage stage, List<Case> cases, List<Case> after) {
        for (Case each : cases) {
            stage.reset(true);
            rig.world().gameMode(SURVIVAL);
            Blanket.run(rig, NAME, stage, each, SURVIVAL);
        }
        for (Case each : after) {
            stage.reset(false);
            rig.run(NAME, each);
        }
    }

    private static void sweep(Rig rig, Module module, Duo duo) {
        int mark = duo == null ? 0 : duo.server().logMark();
        boolean wasOn = rig.ask(mc -> module.isEnabled());
        if (module.isTogglable()) {
            rig.client().switchTo(module, true);
        }
        List<String> refused = new ArrayList<>();
        int tried = 0;
        List<Setting<?>> settings = rig.ask(mc -> List.copyOf(module.allSettings()));
        for (Setting<?> setting : settings) {
            for (Tweak tweak : Tweaks.of(setting, duo == null)) {
                String problem = rig.ask(mc -> tweak.apply().get());
                rig.ticks(duo == null ? HELD_TICKS : SERVED_TICKS);
                tried++;
                if (problem != null) {
                    refused.add(problem);
                }
                if (left(rig)) {
                    leftWith(rig, module, duo, mark, tweak.label());
                    return;
                }
            }
            rig.act(mc -> {
                if (setting.hasDefault()) {
                    setting.reset();
                }
            });
        }
        if (module.isTogglable()) {
            rig.client().switchTo(module, wasOn);
        }
        rig.ticks(HELD_TICKS);
        rig.note(tried + " values over " + settings.size() + " settings");
        rig.expect(refused.isEmpty(), "Some values did not take. " + refused);
        if (duo != null) {
            List<String> kicks = duo.server().allHeard("kick", mark);
            rig.expect(kicks.isEmpty(), "The server kicked " + kicks);
        }
    }

    private static boolean left(Rig rig) {
        return rig.ask(mc -> mc.player == null || mc.level == null);
    }

    private static void leftWith(Rig rig, Module module, Duo duo, int mark, String label) {
        rig.client().restoreDefaults();
        if (LEAVERS.contains(module.getName())) {
            rig.note("It left the world with " + label + " as it is made to");
            return;
        }
        String kicks = duo == null ? "" : " The server said " + duo.server().allHeard("kick", mark);
        throw new RigFailure("The world was lost with " + label + "." + kicks);
    }

    private static void roundTrip(Rig rig, List<Module> modules) {
        ConfigManager config = rig.ask(mc -> OfflineClient.INSTANCE.getConfigManager());
        Map<String, String> saved = rig.ask(mc -> {
            Map<String, String> values = new LinkedHashMap<>();
            for (Module module : modules) {
                for (Setting<?> setting : module.allSettings()) {
                    Tweak change = setting.saves() ? Tweaks.change(setting) : null;
                    if (change != null) {
                        change.apply().get();
                        values.put(module.getName() + " " + setting.getName(), setting.getValueString());
                    }
                }
            }
            config.saveNow();
            return values;
        });
        rig.client().restoreDefaults();
        rig.ticks(HELD_TICKS);
        List<String> lost = rig.ask(mc -> {
            config.load();
            List<String> changed = new ArrayList<>();
            for (Module module : modules) {
                for (Setting<?> setting : module.allSettings()) {
                    String was = saved.get(module.getName() + " " + setting.getName());
                    if (was != null && !was.equals(setting.getValueString())) {
                        changed.add(module.getName() + " " + setting.getName() + " was saved as " + was
                            + " and came back as " + setting.getValueString());
                    }
                }
            }
            return changed;
        });
        rig.client().restoreDefaults();
        rig.act(mc -> config.saveNow());
        rig.note(saved.size() + " settings were changed and saved and loaded");
        rig.expect(lost.isEmpty(), lost.size() + " settings came back changed. "
            + lost.subList(0, Math.min(MOST_TOLD, lost.size())));
    }

    // StashFinder started with two ignored supports below version six. A save below it that holds
    // just those two takes the start of this version. A list the player picked stays. The two in a
    // save of this version stay as well.
    private static void oldSave(Rig rig) {
        RegistryListSetting<?> supports = (RegistryListSetting<?>) rig.client().module(FINDER).getSetting(SUPPORTS);
        Set<String> start = picked(rig, supports);
        Set<String> first = Set.of(TUFF_BRICKS, BARREL);
        try {
            Set<String> taken = loaded(rig, supports, BEFORE_THE_FLOORS, first);
            Set<String> kept = loaded(rig, supports, BEFORE_THE_FLOORS, Set.of(TUFF_BRICKS));
            Set<String> current = loaded(rig, supports, BEFORE_THE_FLOORS + 1, first);
            rig.note("The list starts with " + start);
            rig.expect(start.size() > first.size(), "The list starts with no more than " + start);
            rig.expect(taken.equals(start), "An older save with the first two supports came back as " + taken);
            rig.expect(kept.equals(Set.of(TUFF_BRICKS)), "A list the player picked came back as " + kept);
            rig.expect(current.equals(first), "The two supports in a save of this version came back as " + current);
        } finally {
            rig.client().restoreDefaults();
            rig.act(mc -> OfflineClient.INSTANCE.getConfigManager().saveNow());
        }
    }

    // What the list holds once a profile of that version with those supports is loaded.
    private static Set<String> loaded(Rig rig, RegistryListSetting<?> supports, int version, Set<String> saved) {
        JsonArray list = new JsonArray();
        saved.forEach(list::add);
        JsonObject settings = new JsonObject();
        settings.add(SUPPORTS, list);
        JsonObject module = new JsonObject();
        module.add("settings", settings);
        JsonObject modules = new JsonObject();
        modules.add(FINDER, module);
        JsonObject root = new JsonObject();
        root.addProperty("version", version);
        root.add("modules", modules);
        Path file = DataFiles.jsonFile(DataFiles.path("profiles"), PROFILE);
        try {
            Files.createDirectories(file.getParent());
            Files.writeString(file, root.toString());
            rig.client().command("profile load " + PROFILE);
            return picked(rig, supports);
        } catch (IOException e) {
            throw new RigFailure("The profile " + file + " could not be written", e);
        } finally {
            rig.client().command("profile delete " + PROFILE);
        }
    }

    private static Set<String> picked(Rig rig, RegistryListSetting<?> supports) {
        return rig.ask(mc -> {
            Set<String> ids = new TreeSet<>();
            for (Identifier id : supports.getValue()) {
                ids.add(id.toString());
            }
            return ids;
        });
    }
}
