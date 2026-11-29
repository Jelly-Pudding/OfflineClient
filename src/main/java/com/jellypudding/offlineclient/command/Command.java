package com.jellypudding.offlineclient.command;

import com.jellypudding.offlineclient.OfflineClient;
import com.jellypudding.offlineclient.config.ServerStore;
import com.jellypudding.offlineclient.module.Module;
import com.jellypudding.offlineclient.setting.ActionSetting;
import com.jellypudding.offlineclient.setting.Defaults;
import com.jellypudding.offlineclient.setting.Setting;
import com.jellypudding.offlineclient.util.Armed;
import com.jellypudding.offlineclient.util.ChatUtil;
import com.jellypudding.offlineclient.util.Hop;
import com.jellypudding.offlineclient.util.Tally;
import net.minecraft.world.phys.Vec3;

import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.OptionalDouble;
import java.util.OptionalInt;

public abstract class Command {

    private final String name;
    private final String description;
    private final String usage;
    private final String[] aliases;

    protected Command(String name, String description, String usage, String... aliases) {
        this.name = name;
        this.description = description;
        this.usage = usage;
        this.aliases = aliases;
    }

    public String getName() {
        return name;
    }

    public String getDescription() {
        return description;
    }

    public String getUsage() {
        return usage;
    }

    protected void usage() {
        usage(usage);
    }

    protected void usage(String form) {
        ChatUtil.error("Type " + OfflineClient.INSTANCE.getCommandManager().getPrefix() + form);
    }

    protected static String words(String[] args, int from) {
        return String.join(" ", Arrays.copyOfRange(args, from, args.length));
    }

    protected static OptionalDouble number(String text) {
        double value;
        try {
            value = Double.parseDouble(text);
        } catch (NumberFormatException e) {
            value = Double.NaN;
        }
        if (!Double.isFinite(value)) {
            ChatUtil.error(text + " is not a number.");
            return OptionalDouble.empty();
        }
        return OptionalDouble.of(value);
    }

    protected static OptionalInt wholeNumber(String text) {
        try {
            return OptionalInt.of(Integer.parseInt(text));
        } catch (NumberFormatException e) {
            ChatUtil.error(text + " is not a whole number.");
            return OptionalInt.empty();
        }
    }

    protected static OptionalDouble coordinate(String text, double here) {
        if (!text.startsWith("~")) {
            return number(text);
        }
        if (text.length() == 1) {
            return OptionalDouble.of(here);
        }
        OptionalDouble offset = number(text.substring(1));
        return offset.isPresent() ? OptionalDouble.of(here + offset.getAsDouble()) : offset;
    }

    protected static Vec3 coordinates(String[] args, int from, Vec3 here) {
        OptionalDouble x = coordinate(args[from], here.x);
        OptionalDouble y = x.isPresent() ? coordinate(args[from + 1], here.y) : OptionalDouble.empty();
        OptionalDouble z = y.isPresent() ? coordinate(args[from + 2], here.z) : OptionalDouble.empty();
        return z.isPresent() ? new Vec3(x.getAsDouble(), y.getAsDouble(), z.getAsDouble()) : null;
    }

    protected static Vec3 flatCoordinates(String[] args, int from, Vec3 here) {
        OptionalDouble x = coordinate(args[from], here.x);
        OptionalDouble z = x.isPresent() ? coordinate(args[from + 1], here.z) : OptionalDouble.empty();
        return z.isPresent() ? new Vec3(x.getAsDouble(), here.y, z.getAsDouble()) : null;
    }

    protected static void hopTo(Vec3 spot, String done) {
        Hop.travel(spot, Hop.telling(done));
    }

    protected static void press(ActionSetting action) {
        int before = ChatUtil.written();
        if (!action.press()) {
            ChatUtil.message("§7Send it again within §f" + Armed.CONFIRM_SECONDS
                + "§7 seconds to " + action.confirmWords() + ".");
            return;
        }
        String result = action.result();
        if (result != null && ChatUtil.written() == before) {
            ChatUtil.message("§7" + result + ".");
        }
    }

    protected static void resetAll(String name, Collection<? extends Setting<?>> settings) {
        Defaults.Change change = Defaults.reset(name, settings);
        if (change == null) {
            ChatUtil.message("§b" + name + " §7is already at its defaults.");
            return;
        }
        ChatUtil.undoable("§7Put back §f" + Tally.counted(change.size(), "setting") + "§7 in §b" + name + "§7.",
            change);
    }

    // A line holding a secret joins the chat history once the command returns. It is taken out
    // again on the next pass of the game thread.
    protected static void forgetTypedLine(String secret) {
        String prefix = OfflineClient.INSTANCE.getCommandManager().getPrefix();
        OfflineClient.MC.schedule(() -> OfflineClient.MC.gui.hud.getChat().getRecentChat()
            .removeIf(line -> line.startsWith(prefix) && line.contains(secret)));
    }

    // The words are a subcommand and at most the key of what to forget. The key of where the
    // player is stands in for one left out. It is null where they are nowhere.
    protected void forget(String[] args, ServerStore<?> store, String here, String keyWord, String noun) {
        String typed = name + " " + args[0].toLowerCase(Locale.ROOT) + " ";
        if (args.length > 2) {
            usage(typed + "[" + keyWord + "]");
            return;
        }
        String key = args.length == 2 ? args[1].toLowerCase(Locale.ROOT) : here;
        if (key == null) {
            usage(typed + "<" + keyWord + ">");
        } else if (store.remove(key)) {
            ChatUtil.message("§7Forgot the " + noun + " for §b" + key + "§7.");
        } else {
            ChatUtil.error("No " + noun + " is saved for " + key + ".");
        }
    }

    protected static void listKeys(ServerStore<?> store, String nouns) {
        List<String> keys = store.servers();
        if (keys.isEmpty()) {
            ChatUtil.message("§7No " + nouns + " are saved.");
            return;
        }
        ChatUtil.message("§3" + ChatUtil.capitalised(nouns) + " saved for §b" + String.join("§7 §b", keys));
    }

    protected Module module(String name) {
        Module module = OfflineClient.INSTANCE.getModuleManager().get(name);
        if (module == null) {
            ChatUtil.error("There is no module called " + name + ".");
        }
        return module;
    }

    public boolean matches(String input) {
        if (name.equalsIgnoreCase(input)) {
            return true;
        }
        for (String alias : aliases) {
            if (alias.equalsIgnoreCase(input)) {
                return true;
            }
        }
        return false;
    }

    public abstract void execute(String[] args);

    public List<String> complete(String[] tokens, int index, String current) {
        return List.of();
    }
}
