package com.jellypudding.offlineclient.rig.suite;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.jellypudding.offlineclient.OfflineClient;
import com.jellypudding.offlineclient.command.Command;
import com.jellypudding.offlineclient.config.NameStore;
import com.jellypudding.offlineclient.config.PreferencesChecks;
import com.jellypudding.offlineclient.event.EventBus;
import com.jellypudding.offlineclient.event.events.PacketReceiveEvent;
import com.jellypudding.offlineclient.friend.FriendManager;
import com.jellypudding.offlineclient.gui.AccountsScreen;
import com.jellypudding.offlineclient.gui.ClickGuiScreen;
import com.jellypudding.offlineclient.gui.RecoveryScreen;
import com.jellypudding.offlineclient.gui.StudioChecks;
import com.jellypudding.offlineclient.gui.StudioScreen;
import com.jellypudding.offlineclient.gui.TabScreen;
import com.jellypudding.offlineclient.gui.WindowGuiScreen;
import com.jellypudding.offlineclient.hud.HudElement;
import com.jellypudding.offlineclient.module.Module;
import com.jellypudding.offlineclient.modules.misc.HudModule;
import com.jellypudding.offlineclient.modules.player.CameraChecks;
import com.jellypudding.offlineclient.rig.RigConfig;
import com.jellypudding.offlineclient.rig.core.Case;
import com.jellypudding.offlineclient.rig.core.Drawn;
import com.jellypudding.offlineclient.rig.core.JoinGap;
import com.jellypudding.offlineclient.rig.core.LogFile;
import com.jellypudding.offlineclient.rig.core.LogRules;
import com.jellypudding.offlineclient.rig.core.Rig;
import com.jellypudding.offlineclient.rig.core.RigFailure;
import com.jellypudding.offlineclient.rig.core.Stage;
import com.jellypudding.offlineclient.rig.core.WindowPlace;
import com.jellypudding.offlineclient.rig.core.World;
import com.jellypudding.offlineclient.rig.duo.Duo;
import com.jellypudding.offlineclient.rig.duo.LocalSocks;
import com.jellypudding.offlineclient.rig.duo.PaperServer;
import com.jellypudding.offlineclient.setting.Setting;
import com.jellypudding.offlineclient.util.GlideMirror;
import com.jellypudding.offlineclient.util.GlideSwitch;
import com.jellypudding.offlineclient.util.OwnId;
import com.jellypudding.offlineclient.util.Tally;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.ModContainer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.worldselection.WorldCreationUiState;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.protocol.game.ClientboundSetEntityDataPacket;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.MixinEnvironment;
import org.spongepowered.asm.mixin.transformer.ClassInfo;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.stream.Stream;

// The game starts with the client in it and nothing went wrong on the way to the title screen.
public final class BootSuite implements Suite {

    private static final String NAME = "Boot";
    private static final String CLIENT_MOD = "offlineclient";
    private static final String MIXIN_CONFIG = "offlineclient.mixins.json";
    private static final String LOG_FILE = "logs/latest.log";
    private static final int TITLE_TICKS = 600;
    private static final int FADE_TICKS = 40;
    private static final int CLICK_TICKS = 4;
    private static final String STRANGER = "Herobrine";
    private static final String BACK = "back";
    private static final int MOST_TOLD = 6;
    private static final String OWN_SERVER = "its own server";
    private static final String PAPER_SERVER = "a Paper server";
    private static final String JOIN_GAP = "a packet that comes whilst a join makes the player is read without a fault";
    private static final String CUT_IN_CASE = "a case the machine cuts off from " + PAPER_SERVER + " runs once more";
    private static final String CUT_BEFORE = "a stage the machine cuts off from " + PAPER_SERVER
        + " is made ready once more";
    private static final String CUT_PROXY = "rigcut";
    private static final int JOINED_TICKS = 20;
    private static final int LOST_TICKS = 100;
    private static final int HEARD_ROUNDS = 20;
    private static final List<String> HEARD_BLOCKS = List.of("stone", "glass");
    // No game draws this one out when it is taken away.
    private static final String HEARD_ENTITY = "block_display";
    // A drop from here kills and leaves the player in the air when the stage is tidied.
    private static final int DROP = 120;
    private static final double DEADLY_FALL = 25;
    private static final int FALL_TICKS = 80;
    private static final float FULL_HEALTH = 20;

    @Override
    public String name() {
        return NAME;
    }

    @Override
    public void run(Rig rig) {
        List<Case> cases = new ArrayList<>(List.of(
            Case.of("the game reaches the title screen", BootSuite::title),
            Case.of("customization preferences", PreferencesChecks::verify),
            Case.of("customization camera", CameraChecks::verify),
            Case.of("customization catalog", StudioChecks::catalog),
            Case.of("customization accounts", BootSuite::accounts),
            Case.of("customization profiles", StudioChecks::profiles),
            Case.of("customization entry points", BootSuite::studioButtons),
            Case.of("customization studio", BootSuite::studio),
            Case.of("the game makes no sound", BootSuite::silent),
            Case.of("the window of the game leaves the keyboard alone", BootSuite::keyboard),
            Case.of("every mixin of the client applied", BootSuite::mixins),
            Case.of("the client registered its modules commands and HUD pieces", BootSuite::registered),
            Case.of("the log holds no fault of the client", BootSuite::cleanLog)));
        if (RigConfig.ownerData()) {
            cases.add(Case.of("the owner's settings load without an error", BootSuite::ownerSettings));
        }
        if (!FabricLoader.getInstance().isDevelopmentEnvironment()) {
            cases.add(Case.of("the client came out of the built jar", BootSuite::fromJar));
        }
        cases.add(Case.of("the buttons of the client on the title screen open their screens", BootSuite::titleButtons));
        for (Case each : rig.wanted(NAME, cases)) {
            rig.run(NAME, each);
        }
        if (rig.wants(NAME, JOIN_GAP)) {
            rig.run(NAME, Case.of(JOIN_GAP, BootSuite::joinGap));
        }
        List<Case> alone = rig.wanted(NAME, footing(OWN_SERVER));
        if (!alone.isEmpty()) {
            rig.openWorld(WorldCreationUiState.SelectedGameMode.CREATIVE);
            try {
                alone.forEach(each -> rig.run(NAME, each));
            } finally {
                rig.closeWorld();
            }
        }
        onPaper(rig);
    }

    // The footing again on a Paper server and then the two moments the machine can cut the game
    // off from it. Each has to come out as one more go.
    private static void onPaper(Rig rig) {
        List<Case> served = rig.wanted(NAME, footing(PAPER_SERVER));
        List<String> cuts = Stream.of(CUT_IN_CASE, CUT_BEFORE).filter(name -> rig.wants(NAME, name)).toList();
        if (served.isEmpty() && cuts.isEmpty()) {
            return;
        }
        if (!Duo.available()) {
            served.forEach(each -> rig.skip(NAME, each.name(), Duo.NO_SERVER));
            cuts.forEach(name -> rig.skip(NAME, name, Duo.NO_SERVER));
            return;
        }
        Duo duo = Duo.alone(rig, PaperServer.Setup.plain());
        try {
            Stage stage = new Stage(rig);
            Runnable back = () -> {
                if (!stage.worldStands()) {
                    duo.rejoin();
                }
            };
            served.forEach(each -> rig.run(NAME, each, back));
            if (cuts.contains(CUT_IN_CASE)) {
                Cut cut = new Cut(duo);
                rig.run(NAME, Case.of(CUT_IN_CASE, each -> {
                    cut.once(each);
                    Stage.expectAlive(each);
                }), back);
            }
            if (cuts.contains(CUT_BEFORE)) {
                Cut cut = new Cut(duo);
                rig.run(NAME, Case.of(CUT_BEFORE, Stage::expectAlive), () -> {
                    back.run();
                    cut.once(rig);
                    Stage.expectAlive(rig);
                });
            }
        } finally {
            duo.close();
        }
    }

    // Cuts the line to the server the first time it is asked and never again. The game joins
    // through a proxy of the rig and the proxy resets the line the way the machine does.
    private static final class Cut {

        private final Duo duo;
        private boolean done;

        private Cut(Duo duo) {
            this.duo = duo;
        }

        private void once(Rig rig) {
            if (done) {
                return;
            }
            done = true;
            try (LocalSocks socks = LocalSocks.open()) {
                rig.client().command("proxy add " + CUT_PROXY + " 127.0.0.1:" + socks.port() + " socks5");
                rig.client().command("proxy use " + CUT_PROXY);
                try {
                    duo.rejoin();
                    rig.ticks(JOINED_TICKS);
                    socks.reset();
                    rig.until("the game to lose the server", LOST_TICKS, mc -> mc.player == null);
                } finally {
                    rig.client().disable("Proxy");
                    rig.client().command("proxy remove " + CUT_PROXY);
                }
            } catch (IOException e) {
                throw new RigFailure("The proxy that cuts the line could not be opened", e);
            }
        }
    }

    // What every case leans on. Each kind of server has to get it right.
    private static List<Case> footing(String server) {
        return List.of(Case.of("the game has heard " + server + " before a case looks", BootSuite::heard),
            Case.of("the stage takes a falling player home unhurt on " + server, BootSuite::landsUnhurt));
    }

    // The game makes the player a few lines before it gives it the id of the join and asking a
    // player with no id for one throws. A packet about the player that comes in that moment has
    // to be told for its own all the same. Both glide helpers read such packets on every join.
    private static void joinGap(Rig rig) {
        rig.act(mc -> {
            GlideSwitch.get();
            GlideMirror.get();
        });
        List<String> seen = new CopyOnWriteArrayList<>();
        JoinGap.arm(id -> {
            LocalPlayer player = Minecraft.getInstance().player;
            seen.add(player == null ? "no player" : OwnId.is(id) ? "known" : "the id of the join is not known");
            EventBus bus = OfflineClient.INSTANCE.getEventBus();
            bus.post(new PacketReceiveEvent(new ClientboundSetEntityDataPacket(id, List.of())));
            bus.post(new PacketReceiveEvent(new ClientboundSetEntityMotionPacket(id, Vec3.ZERO)));
        });
        rig.openWorld(WorldCreationUiState.SelectedGameMode.CREATIVE);
        try {
            rig.expect(seen.equals(List.of("known")), "The moment between the player and its id showed " + seen);
        } finally {
            rig.closeWorld();
        }
    }

    // Every case leans on this. A server sends what it changed a tick later and a look that came
    // at once would see the world from before.
    private static void heard(Rig rig) {
        World world = rig.world();
        BlockPos spot = rig.ask(mc -> mc.player.blockPosition()).offset(2, 1, 0);
        for (int round = 0; round < HEARD_ROUNDS; round++) {
            String block = HEARD_BLOCKS.get(round % HEARD_BLOCKS.size());
            world.setBlock(spot, block);
            String seen = rig.ask(mc -> BuiltInRegistries.BLOCK.getKey(mc.level.getBlockState(spot).getBlock())
                .getPath());
            rig.expect(seen.equals(block), "The game held " + seen + " where the server had put " + block
                + " in round " + round);
            world.command("summon " + HEARD_ENTITY + " " + World.at(spot.above()));
            rig.expect(displays(rig) == 1, "The game did not hold what the server summoned in round " + round);
            world.command("kill @e[type=" + HEARD_ENTITY + "]");
            rig.expect(displays(rig) == 0, "The game still held what the server took away in round " + round);
        }
        world.setBlock(spot, "air");
        rig.note("The game had heard of " + HEARD_ROUNDS + " blocks and as many entities made and taken away");
    }

    // A case may end with the player in the air. The stage of the next one is where they land.
    private static void landsUnhurt(Rig rig) {
        World world = rig.world();
        Stage stage = new Stage(rig);
        BlockPos home = stage.home();
        // No fall hurts in creative. A Paper server has the player in survival and refuses the line.
        world.attempt("gamemode survival " + world.player());
        world.teleport(home.getX() + 0.5, home.getY() + DROP, home.getZ() + 0.5, 0, 0);
        Props.await(rig, "the server to count a deadly fall", FALL_TICKS, () -> world.fall() >= DEADLY_FALL);
        double counted = world.fall();
        stage.reset(false);
        Props.await(rig, "the server to settle the fall", FALL_TICKS, () -> world.fall() == 0);
        float health = world.health();
        rig.note("The server had counted a fall of " + Tally.blocks(counted) + " when the stage was tidied");
        rig.expect(health == FULL_HEALTH, "That fall left the player " + health + " health on the stage");
    }

    private static int displays(Rig rig) {
        return rig.ask(mc -> {
            int found = 0;
            for (Entity entity : mc.level.entitiesForRendering()) {
                if (entity.getType() == EntityTypes.BLOCK_DISPLAY) {
                    found++;
                }
            }
            return found;
        });
    }

    private static void title(Rig rig) {
        int waited = rig.until("the title screen", TITLE_TICKS, mc -> mc.gui.screen() instanceof TitleScreen);
        rig.ticks(FADE_TICKS);
        rig.controls().parkPointer();
        rig.frames().capture("title");
        rig.note("The title screen came " + waited + " ticks after the tests began");
    }

    // Recovery and the two lists by real clicks. Clearing the friends asks for a second click.
    private static void studioButtons(Rig rig) {
        try {
            for (boolean window : List.of(false, true)) {
                rig.act(mc -> mc.gui.setScreen(window ? new WindowGuiScreen()
                    : new ClickGuiScreen()));
                click(rig, "Studio");
                rig.expect(rig.ask(mc -> mc.gui.screen() instanceof StudioScreen),
                    "Studio missing in " + (window ? "window" : "panels"));
                click(rig, "Themes");
                rig.frames().shot(window ? "window-studio" : "panels-studio");
                click(rig, "Undo");
            }
        } finally {
            rig.act(mc -> mc.gui.setScreen(new TitleScreen()));
        }
    }

    private static void accounts(Rig rig) {
        try {
            click(rig, "Accounts");
            rig.expect(rig.ask(mc -> mc.gui.screen() instanceof AccountsScreen),
                "Accounts screen did not open");
            rig.controls().press(InputConstants.KEY_TAB);
            rig.controls().type("TestAlias");
            click(rig, "Add alias");
            click(rig, "Use");
            rig.expect(rig.ask(mc -> "TestAlias".equals(NameStore.get().inUse())
                && !"TestAlias".equals(mc.getUser().getName())), "The alias changed the launcher account");
            click(rig, "Star");
            rig.frames().shot("aliases");
            click(rig, "Privacy");
            rig.frames().shot("privacy");
            click(rig, "Reveal");
            click(rig, "Forget");
            click(rig, "Confirm");
            rig.expect(rig.ask(mc -> NameStore.get().inUse() == null),
                "Removing the current alias did not return to the launcher account");
            click(rig, "Back");
            rig.expect(rig.ask(mc -> mc.gui.screen() instanceof TitleScreen), "Accounts did not return to title");
        } finally {
            rig.act(mc -> mc.gui.setScreen(new TitleScreen()));
        }
    }

    private static void studio(Rig rig) {
        try {
            rig.act(mc -> mc.gui.setScreen(new StudioScreen()));
            rig.ticks(CLICK_TICKS);
            rig.controls().press(InputConstants.KEY_TAB);
            rig.controls().type("AutoDoors Click cooldown");
            rig.ticks(CLICK_TICKS);
            rig.frames().shot("studio");
            click(rig, "Click cooldown");
            rig.expect(rig.ask(mc -> !OfflineClient.INSTANCE.getModuleManager().get("AutoDoors")
                .getSetting("Click cooldown").getValue().equals(10.0)), "Slider did not move");
            click(rig, "Undo");
            rig.expect(rig.ask(mc -> OfflineClient.INSTANCE.getModuleManager().get("AutoDoors")
                .getSetting("Click cooldown").getValue().equals(10.0)), "Slider undo failed");
            click(rig, "Save");
            click(rig, "Pin");
            click(rig, "Pinned");
            click(rig, "+ step");
            rig.expect(rig.ask(mc -> OfflineClient.INSTANCE.getModuleManager().get("AutoDoors")
                .getSetting("Click cooldown").getValue().equals(11.0)), "Numeric step did not apply");
            click(rig, "Preview");
            click(rig, "Cancel");
            click(rig, "Preview");
            click(rig, "Apply");
            rig.expect(rig.ask(mc -> OfflineClient.INSTANCE.getModuleManager().get("AutoDoors")
                .getSetting("Click cooldown").getValue().equals(10.0)), "Preset did not restore");
            click(rig, "Undo");
            rig.expect(rig.ask(mc -> OfflineClient.INSTANCE.getModuleManager().get("AutoDoors")
                .getSetting("Click cooldown").getValue().equals(11.0)), "Preset undo did not restore");
            click(rig, "Undo");
            rig.expect(rig.ask(mc -> OfflineClient.INSTANCE.getModuleManager().get("AutoDoors")
                .getSetting("Click cooldown").getValue().equals(10.0)), "Numeric undo did not restore");
            click(rig, "Unpin");
            click(rig, "All");
            click(rig, "Full module");
            click(rig, "Expand");
            click(rig, "Compact");
            rig.frames().shot("studio module");
            click(rig, "Fence gates");
            rig.expect(rig.ask(mc -> OfflineClient.INSTANCE.getModuleManager().get("AutoDoors")
                .getSetting("Fence gates").isChanged()), "Switch did not change");
            click(rig, "Changed");
            click(rig, "Undo");
            rig.expect(rig.ask(mc -> !OfflineClient.INSTANCE.getModuleManager().get("AutoDoors")
                .getSetting("Fence gates").isChanged()), "Switch undo failed");
            click(rig, "Accounts");
            click(rig, "Back");
            rig.expect(rig.ask(mc -> mc.gui.screen() instanceof StudioScreen),
                "Accounts did not return to Studio");
        } finally {
            rig.act(mc -> mc.gui.setScreen(new TitleScreen()));
        }
    }

    private static void titleButtons(Rig rig) {
        FriendManager friends = OfflineClient.INSTANCE.getFriendManager();
        rig.act(mc -> friends.add(STRANGER));
        try {
            click(rig, "Recovery");
            rig.expect(rig.ask(mc -> mc.gui.screen() instanceof RecoveryScreen), "Recovery opened no screen");
            click(rig, "Clear friends");
            rig.expect(rig.ask(mc -> friends.isFriend(STRANGER)), "One click cleared the friends");
            click(rig, "Click again to confirm");
            rig.expect(!rig.ask(mc -> friends.isFriend(STRANGER)), "A second click left the friends as they were");
            click(rig, BACK);
            for (String list : List.of("Names", "Proxies")) {
                rig.expect(rig.ask(mc -> mc.gui.screen() instanceof TitleScreen), "Back did not lead to the title"
                    + " screen before " + list);
                click(rig, list);
                rig.expect(rig.ask(mc -> mc.gui.screen() instanceof TabScreen), list + " opened no list");
                click(rig, BACK);
            }
            rig.expect(rig.ask(mc -> mc.gui.screen() instanceof TitleScreen), "The last back did not lead to the"
                + " title screen");
        } finally {
            rig.act(mc -> {
                friends.remove(STRANGER);
                if (!(mc.gui.screen() instanceof TitleScreen)) {
                    mc.gui.setScreen(new TitleScreen());
                }
            });
        }
    }

    // A click on words the screen shows. The last of them drawn lies on top.
    private static void click(Rig rig, String words) {
        rig.controls().parkPointer();
        rig.ticks(CLICK_TICKS);
        List<Drawn> found = rig.frames().glance().drawn().stream()
            .filter(each -> each.isText() && each.text().equals(words) && !each.shown().isEmpty()).toList();
        if (found.isEmpty()) {
            throw new RigFailure("The screen shows no " + words);
        }
        Drawn.Box box = found.getLast().shown();
        rig.controls().pointer(box.left() + 2, (box.top() + box.bottom()) / 2.0);
        rig.ticks(1);
        rig.controls().click(InputConstants.MOUSE_BUTTON_LEFT);
        rig.ticks(CLICK_TICKS);
    }

    private static void silent(Rig rig) {
        List<String> loud = rig.ask(mc -> {
            List<String> heard = new ArrayList<>();
            for (SoundSource source : SoundSource.values()) {
                double volume = mc.options.getSoundSourceOptionInstance(source).get();
                if (volume != 0) {
                    heard.add(source.getName() + " at " + volume);
                }
            }
            return heard;
        });
        rig.expect(loud.isEmpty(), "These sound sliders are not at nought " + loud);
    }

    private static void keyboard(Rig rig) {
        boolean held = rig.ask(mc -> WindowPlace.holdsKeyboard(mc.getWindow().handle()));
        rig.expect(!held, "The window of the game holds the keyboard");
    }

    // The mixin library keeps for every mixin the classes it went into. A mixin listed in the
    // client's config that went into none did not apply.
    private static void mixins(Rig rig) throws Exception {
        ModContainer mod = FabricLoader.getInstance().getModContainer(CLIENT_MOD).orElseThrow();
        Path file = mod.findPath(MIXIN_CONFIG).orElseThrow();
        JsonObject config = JsonParser.parseString(Files.readString(file)).getAsJsonObject();
        String home = config.get("package").getAsString();
        List<String> listed = new ArrayList<>();
        for (String list : List.of("mixins", "client")) {
            JsonArray names = config.has(list) ? config.getAsJsonArray(list) : new JsonArray();
            for (JsonElement name : names) {
                listed.add(name.getAsString());
            }
        }
        // Loads every class a mixin aims at. The mixins that can apply have applied after this.
        rig.act(mc -> MixinEnvironment.getCurrentEnvironment().audit());
        List<String> missing = new ArrayList<>();
        for (String name : listed) {
            ClassInfo info = ClassInfo.forName((home + "." + name).replace('.', '/'));
            if (info == null || info.getAppliedMixins().isEmpty()) {
                missing.add(name);
            }
        }
        rig.note(listed.size() + " mixins are listed and " + (listed.size() - missing.size()) + " applied");
        if (missing.isEmpty()) {
            return;
        }
        throw new RigFailure("These mixins did not apply " + missing + reasons(rig, missing));
    }

    private static String reasons(Rig rig, List<String> missing) {
        StringBuilder reasons = new StringBuilder();
        for (LogFile.Entry entry : wholeLog(rig)) {
            if (entry.isError() || entry.isWarning()) {
                for (String name : missing) {
                    if (entry.text().contains(name)) {
                        reasons.append(" | ").append(entry.firstLine());
                        break;
                    }
                }
            }
        }
        return reasons.toString();
    }

    private static List<LogFile.Entry> wholeLog(Rig rig) {
        Path folder = rig.ask(mc -> mc.gameDirectory.toPath());
        return new LogFile(folder.resolve(LOG_FILE)).readNew();
    }

    private static void registered(Rig rig) {
        List<String> problems = rig.ask(mc -> {
            List<String> found = new ArrayList<>();
            List<Module> modules = OfflineClient.INSTANCE.getModuleManager().getAll();
            Set<String> names = new HashSet<>();
            for (Module module : modules) {
                if (!names.add(Setting.idFor(module.getName()))) {
                    found.add("two modules are called " + module.getName());
                }
                if (OfflineClient.INSTANCE.getModuleManager().get(module.getName()) != module) {
                    found.add("the module " + module.getName() + " is not found by its name");
                }
                if (module.getDescription() == null || module.getDescription().isBlank()) {
                    found.add("the module " + module.getName() + " has no description");
                }
                Set<String> settings = new HashSet<>();
                for (Setting<?> setting : module.playerSettings()) {
                    if (!settings.add(setting.id())) {
                        found.add(module.getName() + " has two settings typed as " + setting.id());
                    }
                }
            }
            Set<String> commandNames = new HashSet<>();
            List<Command> commands = OfflineClient.INSTANCE.getCommandManager().getCommands();
            for (Command command : commands) {
                if (!commandNames.add(command.getName())) {
                    found.add("two commands are called " + command.getName());
                }
                if (OfflineClient.INSTANCE.getCommandManager().find(command.getName()) != command) {
                    found.add("the command " + command.getName() + " is not found by its name");
                }
            }
            List<HudElement> pieces = OfflineClient.INSTANCE.getModuleManager().get(HudModule.class).getManager().all();
            Set<String> pieceNames = new HashSet<>();
            for (HudElement piece : pieces) {
                if (!pieceNames.add(piece.getName())) {
                    found.add("two HUD pieces are called " + piece.getName());
                }
            }
            if (modules.isEmpty() || commands.isEmpty() || pieces.isEmpty()) {
                found.add("a list is empty");
            }
            found.addFirst(modules.size() + " modules and " + commands.size() + " commands and " + pieces.size()
                + " HUD pieces");
            return found;
        });
        rig.note(problems.removeFirst());
        rig.expect(problems.isEmpty(), "The lists of the client are not sound " + problems);
    }

    private static void cleanLog(Rig rig) {
        List<LogFile.Entry> entries = wholeLog(rig);
        List<LogRules.Fault> faults = rig.rules().faults(entries);
        long warnings = entries.stream().filter(LogRules::clientWarning).count();
        rig.note("The log holds " + entries.size() + " entries up to here and " + warnings
            + " warnings of the client");
        if (faults.isEmpty()) {
            return;
        }
        List<String> told = faults.stream().limit(MOST_TOLD).map(LogRules.Fault::brief).toList();
        throw new RigFailure(faults.size() + " faults in the log " + told);
    }

    // A jar run that played the classes after all would prove nothing about the jar.
    private static void fromJar(Rig rig) {
        List<Path> origin = FabricLoader.getInstance().getModContainer(CLIENT_MOD).orElseThrow().getOrigin()
            .getPaths();
        rig.note("The mod loader found the client in " + origin);
        rig.expect(origin.size() == 1 && Files.isRegularFile(origin.getFirst()), "The client came out of " + origin
            + " and not out of one file");
    }

    // The run began with a copy of the owner's own data folder. Loading it may log nothing bad.
    private static void ownerSettings(Rig rig) {
        List<String> bad = new ArrayList<>();
        for (LogFile.Entry entry : wholeLog(rig)) {
            if (rig.rules().judge(entry) != null || LogRules.clientWarning(entry)) {
                bad.add(entry.brief());
            }
        }
        int changed = rig.ask(mc -> {
            int count = 0;
            for (Module module : OfflineClient.INSTANCE.getModuleManager().getAll()) {
                for (Setting<?> setting : module.getSettings()) {
                    count += setting.isChanged() ? 1 : 0;
                }
            }
            return count;
        });
        int switchedOn = rig.ask(mc -> OfflineClient.INSTANCE.getModuleManager().getEnabled().size());
        rig.note("Away from their defaults " + Tally.counted(changed, "setting") + ". Switched on "
            + Tally.counted(switchedOn, "module"));
        rig.expect(changed > 0, "No setting differs from its default. The copy of the settings was not read");
        rig.expect(bad.isEmpty(), "Loading the settings logged " + bad);
    }
}
