package com.jellypudding.offlineclient.gui;

import com.jellypudding.offlineclient.config.LocalPreferences;
import com.jellypudding.offlineclient.module.Module;
import com.jellypudding.offlineclient.modules.player.AutoDoors;
import com.jellypudding.offlineclient.modules.player.Rotation;
import com.jellypudding.offlineclient.setting.NumberSetting;
import com.jellypudding.offlineclient.setting.Setting;
import com.jellypudding.offlineclient.setting.TextSetting;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Locale;

final class SettingCatalog {
    enum Filter { ALL, CHANGED, PINNED }

    record Row(Module module, Setting<?> setting, String key, String words) {
        boolean pinned() {
            return LocalPreferences.get().flag("pins", key);
        }

        boolean changed() {
            return setting != null ? setting.isChanged() : family().stream().anyMatch(Setting::isChanged);
        }

        String title() {
            return setting == null ? module.getName() : setting.getName();
        }

        boolean accepts(Filter filter, String query) {
            return switch (filter) {
                case ALL -> true;
                case PINNED -> pinned();
                case CHANGED -> changed();
            } && words.contains(query);
        }

        List<Setting<?>> family() {
            if (setting == null) {
                return module.playerSettings().stream().filter(SettingCatalog::publicRow).toList();
            }
            List<Setting<?>> group = new ArrayList<>();
            for (Setting<?> candidate : module.playerSettings()) {
                if (publicRow(candidate) && under(candidate, setting)) {
                    group.add(candidate);
                }
            }
            return group;
        }

        SettingBlock block() {
            if (setting == null) {
                return new SettingBlock(module, module.getName(), family(), module.getKeybind(),
                    "The bind and enabled state stay as they are.");
            }
            if (setting == module.getKeybind()) {
                return new SettingBlock(module, module.getName(), List.of(), module.getKeybind(), "");
            }
            List<Setting<?>> controls = new ArrayList<>();
            for (Setting<?> row = setting; row != null; row = row.getParent()) {
                if (publicRow(row)) {
                    controls.addFirst(row);
                }
            }
            for (Setting<?> row : family()) {
                if (row != setting) {
                    controls.add(row);
                }
            }
            return new SettingBlock(module, module.getName(), controls, null, "Only this group is shown.");
        }

        String help() {
            if (setting == null) {
                return switch (module) {
                    case Rotation rotation -> rotation.preview();
                    case AutoDoors doors -> doors.timing();
                    default -> module.getDescription();
                };
            }
            if (!setting.isVisible()) {
                Setting<?> parent = setting.getParent();
                return parent == null ? "Unavailable in the current mode" : "Requires " + parent.getName() + " to be active";
            }
            String base = setting instanceof TextSetting ? null : setting.defaultText();
            String help = base == null ? "" : "Default " + base + "   ";
            if (setting instanceof NumberSetting number) {
                help += "Slider " + number.getSliderMin() + " to " + number.getSliderMax()
                    + "   Step " + number.getStep() + number.unit();
            } else {
                help += setting.getDescription();
            }
            return help;
        }
    }

    private final List<Row> rows = new ArrayList<>();
    private final Map<Module, List<Setting<?>>> fields = new IdentityHashMap<>();
    private final List<Row> modulesOnly = new ArrayList<>();

    SettingCatalog(List<Module> modules) {
        for (Module module : modules) {
            String key = module.getName() + "/";
            String prefix = module.getCategory().getDisplayName() + " " + module.getName() + " ";
            Row heading = new Row(module, null, key,
                normal(prefix + module.getDescription() + " " + String.join(" ", module.tags())));
            rows.add(heading);
            modulesOnly.add(heading);
            List<Setting<?>> controls = module.playerSettings();
            fields.put(module, controls);
            for (Setting<?> setting : controls) {
                if (!publicRow(setting)) {
                    continue;
                }
                rows.add(new Row(module, setting, key + "field/" + setting.getName(),
                    normal(prefix + setting.getName() + " " + setting.label())));
            }
            rows.add(new Row(module, module.getKeybind(), key + "bind", normal(prefix + "bind")));
        }
    }

    private static boolean publicRow(Setting<?> row) {
        return !row.isInternal() && !(row instanceof TextSetting text && text.isSecret());
    }

    private static boolean under(Setting<?> row, Setting<?> ancestor) {
        for (Setting<?> current = row; current != null; current = current.getParent()) {
            if (current == ancestor) {
                return true;
            }
        }
        return false;
    }

    private static String normal(String value) {
        return value.toLowerCase(Locale.ROOT).replace(" ", "");
    }

    List<Row> find(Filter filter, String query) {
        String search = normal(query);
        return rows.stream().filter(row -> row.accepts(filter, search)).toList();
    }

    boolean stale(Module module) {
        return !fields.get(module).equals(module.playerSettings());
    }

    List<Row> modules() {
        return modulesOnly;
    }
}
