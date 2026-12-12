package com.jellypudding.offlineclient.rig.core;

import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.world.TestWorldBuilder;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.worldselection.WorldCreationUiState;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Predicate;

// What a case works with. It runs the cases and keeps their results and hands out the helpers
// that play the game the way a player does.
public final class Rig {

    // What the result of a case that ran a second time says. The report lists every such case.
    public static final String RAN_AGAIN = "The machine cut the line to the server and the case ran again";

    private static final String LOG_FILE = "logs/latest.log";
    private static final int MOST_FAULTS_TOLD = 3;
    private static final int MOST_LINES_TOLD = 6;
    private static final String JOIN = " | ";
    private static final String PROVES_NOTHING = "It passes with every module off and proves nothing about one";
    // How the game starts the line of its log that says why it lost a server.
    private static final String LOST_SERVER = "Client disconnected with reason: ";
    // What that line holds when neither the game nor the server ended the line between them.
    private static final String RESET = "java.net.SocketException: Connection reset";
    private static final int LOST_TICKS = 100;
    // Chunks a world of the game's own land shows round the player. The server sends three fewer.
    private static final int LAND_SIGHT = 12;
    private static final int OPENING_SIGHT = 5;

    private final ClientGameTestContext context;
    private final Results results;
    private final Filter filter;
    private final LogFile log;
    private final LogRules rules;
    private final Client client;
    private final Controls controls;
    private final Frames frames;
    private final boolean control;
    private World world;
    private LocalWorld local;

    private final List<String> notes = new ArrayList<>();
    private final List<String> shots = new ArrayList<>();
    private String caseId = "";

    public Rig(ClientGameTestContext context, Path out, String filterWords, boolean control) {
        this.context = context;
        this.control = control;
        this.results = new Results(out);
        this.filter = new Filter(filterWords);
        Path gameFolder = context.computeOnClient(mc -> mc.gameDirectory.toPath());
        this.log = new LogFile(gameFolder.resolve(LOG_FILE));
        this.rules = new LogRules(gameFolder, gameFolder.resolve("../../..").normalize());
        this.client = new Client(this);
        this.controls = new Controls(this);
        this.frames = new Frames(this);
        Uncaught.install();
        Setbacks.install();
    }

    public ClientGameTestContext context() {
        return context;
    }

    public boolean control() {
        return control;
    }

    public Results results() {
        return results;
    }

    public LogFile log() {
        return log;
    }

    public LogRules rules() {
        return rules;
    }

    public Client client() {
        return client;
    }

    public Controls controls() {
        return controls;
    }

    public Frames frames() {
        return frames;
    }

    // The world the run is in. A case that needs one fails without it.
    public World world() {
        if (world == null) {
            throw new RigFailure("This case needs a world and none is open");
        }
        return world;
    }

    // The same when the world must be a single player one whose server a case may ask anything.
    public LocalWorld local() {
        if (local == null) {
            throw new RigFailure("This case needs a single player world and none is open");
        }
        return local;
    }

    // Takes a world something else opened such as a server that runs beside the game.
    public void enter(World other) {
        if (world != null) {
            throw new RigFailure("A world is open already");
        }
        world = other;
    }

    public boolean inWorld() {
        return world != null;
    }

    public LocalWorld openWorld(WorldCreationUiState.SelectedGameMode mode) {
        return open(mode, null);
    }

    // The same with the game's own hills and woods and water grown from the seed. Nothing
    // hostile lives there.
    public LocalWorld openLand(WorldCreationUiState.SelectedGameMode mode, String seed) {
        LocalWorld land = open(mode, seed);
        land.commands("difficulty peaceful", "weather clear");
        // The server grows every chunk in sight. A shorter sight keeps a fresh place quick to reach.
        act(mc -> {
            mc.options.renderDistance().set(LAND_SIGHT);
            mc.options.broadcastOptions();
        });
        return land;
    }

    private LocalWorld open(WorldCreationUiState.SelectedGameMode mode, String seed) {
        if (world != null) {
            throw new RigFailure("A world is open already");
        }
        // A world opens with a short sight. Its first chunks would take too long to grow otherwise.
        // A land world before this one left the sight long.
        act(mc -> mc.options.renderDistance().set(OPENING_SIGHT));
        TestWorldBuilder builder = context.worldBuilder();
        builder.setUseConsistentSettings(seed == null);
        builder.adjustSettings(state -> {
            if (seed != null) {
                state.setSeed(seed);
            }
            state.setGameMode(mode);
            state.setAllowCommands(true);
        });
        TestSingleplayerContext single = builder.create();
        local = new LocalWorld(this, single);
        world = local;
        local.settle();
        return local;
    }

    public void closeWorld() {
        if (world == null) {
            return;
        }
        World closing = world;
        world = null;
        local = null;
        closing.close();
    }

    void forgetWorld() {
        world = null;
        local = null;
    }

    public boolean wants(String suite, String name) {
        return filter.wants(suite, name);
    }

    public List<Case> wanted(String suite, List<Case> cases) {
        return cases.stream().filter(each -> wants(suite, each.name())).toList();
    }

    public void ticks(int count) {
        context.waitTicks(count);
    }

    public <T> T ask(Function<Minecraft, T> question) {
        hear();
        return context.computeOnClient(question::apply);
    }

    public void act(Consumer<Minecraft> action) {
        hear();
        context.runOnClient(action::accept);
    }

    // A case never looks at the client or acts through it before the client has heard what the
    // case told the server.
    void hear() {
        if (world != null) {
            world.hear();
        }
    }

    // Waits until the condition holds and says how many ticks it took. Fails after the limit.
    public int until(String what, int limitTicks, Predicate<Minecraft> condition) {
        for (int waited = 0; waited <= limitTicks; waited++) {
            if (ask(condition::test)) {
                return waited;
            }
            context.waitTick();
        }
        throw new RigFailure("Waited " + limitTicks + " ticks for " + what);
    }

    // How often the server has moved the player since the game began. A case takes the count
    // before and after. The rig's own teleports count as well.
    public int setbacks() {
        return Setbacks.count();
    }

    public void expect(boolean holds, String seen) {
        if (!holds) {
            throw new RigFailure(seen);
        }
    }

    // A line for the result of the running case. It tells what was measured.
    public void note(String words) {
        notes.add(words);
    }

    void addShot(String path) {
        shots.add(path);
    }

    public String caseId() {
        return caseId;
    }

    public void skip(String suite, String name, String why) {
        results.end(new Outcome(suite, name, Verdict.SKIPPED, why, 0, List.of()));
    }

    // One go at a case before its result is written.
    private record Played(String failure, String known, List<LogFile.Entry> logged, long millis) {
    }

    // Runs one case and writes its result. Nothing a case does can stop the cases after it.
    public Outcome run(String suite, Case each) {
        return written(suite, each, played(suite, each, null));
    }

    // The same with the stage made ready first. The machine can cut the line between the game and
    // the test server and a VPN that starts or stops does. A go that ends that way counts for
    // nothing. The stage is made ready again and the case runs once more.
    public Outcome run(String suite, Case each, Runnable ready) {
        Played first = uncut(suite, each, ready);
        if (first != null) {
            return written(suite, each, first);
        }
        ready.run();
        return written(suite, each, played(suite, each, RAN_AGAIN));
    }

    // Null when the machine cut the go off.
    private Played uncut(String suite, Case each, Runnable ready) {
        log.skipToEnd();
        try {
            ready.run();
        } catch (RuntimeException | Error broken) {
            if (cutOff(withWhyLost(log.readNew()))) {
                return null;
            }
            throw broken;
        }
        List<LogFile.Entry> early = log.readNew();
        Played played = played(suite, each, null);
        boolean cut = played.failure() != null && (cutOff(early) || cutOff(played.logged()));
        return cut ? null : played;
    }

    private Played played(String suite, Case each, String note) {
        notes.clear();
        shots.clear();
        if (note != null) {
            notes.add(note);
        }
        caseId = suite + "/" + each.name();
        results.begin(suite, each.name());
        log.skipToEnd();
        Uncaught.clear();
        long started = System.nanoTime();
        String failure = null;
        String known = each.knownFault();
        int said = client.chatMark();
        try {
            each.body().run(this);
            // A dead player can make a case pass for the wrong reason. One that kills on purpose
            // brings the player back before it ends.
            if (world != null && Stage.dead(this)) {
                failure = "The player lay dead when the case ended";
            }
        } catch (KnownFault thrown) {
            failure = thrown.getMessage();
            known = thrown.mark();
        } catch (Throwable thrown) {
            failure = describe(thrown);
        }
        try {
            controls.letGo();
        } catch (Throwable thrown) {
            failure = failure == null ? "The keys could not be let go. " + describe(thrown) : failure;
        }
        long millis = (System.nanoTime() - started) / 1_000_000;
        List<LogFile.Entry> logged = log.readNew();
        if (failure != null) {
            logged = withWhyLost(logged);
            noteWhatWasSaid(said);
            noteLostServer(logged);
        }
        return new Played(failure, known, logged, millis);
    }

    private Outcome written(String suite, Case each, Played played) {
        String failure = played.failure();
        List<String> faults = faultsIn(played.logged());
        if (failure == null && !faults.isEmpty()) {
            failure = String.join(JOIN, faults);
        } else if (failure != null && !faults.isEmpty()) {
            failure = failure + JOIN + String.join(JOIN, faults);
        }
        Outcome outcome = control ? withoutModules(suite, each.name(), failure, played.millis())
            : new Outcome(suite, each.name(), verdict(played.known(), failure), message(played.known(), failure),
                played.millis(), List.copyOf(shots));
        results.end(outcome);
        caseId = "";
        return outcome;
    }

    private static boolean cutOff(List<LogFile.Entry> logged) {
        return logged.stream().anyMatch(entry -> entry.text().startsWith(LOST_SERVER) && entry.text().contains(RESET));
    }

    // The game writes why it lost a server once it has left the world. A go that fails the moment
    // the world is gone ends before that line is there.
    private List<LogFile.Entry> withWhyLost(List<LogFile.Entry> logged) {
        List<LogFile.Entry> all = new ArrayList<>(logged);
        for (int waited = 0; waited < LOST_TICKS && lostUnsaid(all); waited++) {
            context.waitTick();
            all.addAll(log.readNew());
        }
        return all;
    }

    private boolean lostUnsaid(List<LogFile.Entry> logged) {
        return world != null && local == null
            && logged.stream().noneMatch(entry -> entry.text().startsWith(LOST_SERVER))
            && context.computeOnClient(mc -> mc.player == null);
    }

    // The verdict of a control run is the other way round. The case had no module to prove and
    // one that passed all the same would pass whatever its module did.
    private Outcome withoutModules(String suite, String name, String failure, long millis) {
        String told = String.join(JOIN, notes);
        if (failure == null) {
            return new Outcome(suite, name, Verdict.FAILED, join(PROVES_NOTHING, told), millis, List.copyOf(shots));
        }
        String seen = "With every module off " + failure;
        return new Outcome(suite, name, Verdict.PASSED, notes.contains(RAN_AGAIN) ? join(seen, RAN_AGAIN) : seen,
            millis, List.of());
    }

    // A module that gives up says why in chat. The last lines go with a case that failed.
    private void noteWhatWasSaid(int since) {
        try {
            List<String> lines = client.saidSince(since);
            if (!lines.isEmpty()) {
                int from = Math.max(0, lines.size() - MOST_LINES_TOLD);
                notes.add("The client said " + lines.subList(from, lines.size()));
            }
        } catch (RuntimeException gone) {
            notes.add("What the client said could not be read");
        }
    }

    // A server that is gone fails a case for no reason the case can see.
    private void noteLostServer(List<LogFile.Entry> logged) {
        for (LogFile.Entry entry : logged) {
            if (entry.text().startsWith(LOST_SERVER)) {
                notes.add("The game lost the server with " + entry.firstLine().substring(LOST_SERVER.length()));
            }
        }
    }

    private static Verdict verdict(String known, String failure) {
        if (failure == null) {
            return Verdict.PASSED;
        }
        return known == null ? Verdict.FAILED : Verdict.KNOWN_FAULT;
    }

    private String message(String known, String failure) {
        String told = String.join(JOIN, notes);
        if (failure == null) {
            return known == null ? told : join(told, "It passed. The known fault mark can come off [" + known + "]");
        }
        String seen = join(failure, told);
        return known == null ? seen : seen + " [known fault " + known + "]";
    }

    private static String join(String first, String second) {
        if (first.isEmpty() || second.isEmpty()) {
            return first + second;
        }
        return first + JOIN + second;
    }

    private List<String> faultsIn(List<LogFile.Entry> logged) {
        List<String> told = new ArrayList<>();
        List<LogRules.Fault> faults = rules.faults(logged);
        for (LogRules.Fault fault : faults.subList(0, Math.min(MOST_FAULTS_TOLD, faults.size()))) {
            told.add("The log holds " + fault.brief());
        }
        if (faults.size() > MOST_FAULTS_TOLD) {
            told.add("and " + (faults.size() - MOST_FAULTS_TOLD) + " more faults in the log");
        }
        for (String uncaught : Uncaught.drain()) {
            told.add("Uncaught " + uncaught);
        }
        return told;
    }

    public static String describe(Throwable thrown) {
        if (thrown instanceof RigFailure) {
            return thrown.getCause() == null ? thrown.getMessage()
                : thrown.getMessage() + JOIN + describe(thrown.getCause());
        }
        StringBuilder text = new StringBuilder(thrown.toString());
        int told = 0;
        for (StackTraceElement frame : thrown.getStackTrace()) {
            if (frame.getClassName().startsWith("com.jellypudding.offlineclient")) {
                text.append(" at ").append(frame);
                if (++told == MOST_FAULTS_TOLD) {
                    break;
                }
            }
        }
        if (thrown.getCause() != null && thrown.getCause() != thrown) {
            text.append(JOIN).append("caused by ").append(describe(thrown.getCause()));
        }
        return text.toString();
    }
}
