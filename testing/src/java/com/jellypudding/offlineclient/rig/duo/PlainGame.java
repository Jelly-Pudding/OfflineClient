package com.jellypudding.offlineclient.rig.duo;

import com.jellypudding.offlineclient.rig.core.Rig;
import com.jellypudding.offlineclient.rig.core.RigFailure;
import net.fabricmc.loader.api.FabricLoader;

import java.io.File;
import java.io.IOException;
import java.lang.management.ManagementFactory;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;

// A third game with no mod loader and no mod in it. It joins the server by itself and then
// only stands there. What the server holds about it is what a server holds about any plain game
// and the client is held against that.
public final class PlainGame implements AutoCloseable {

    public static final String NAME = "RigPlain";

    private static final String FOLDER = "clientGameTestPlain";
    private static final String MAIN = PlainGameMain.class.getName();
    private static final String RIG_MOD = "offlineclient_rig";
    private static final List<String> SHARED_FILES = List.of("options.txt", "rig-hosts.txt");
    // Options of the mod loader and of the rig mean nothing to a plain game.
    private static final List<String> DROPPED_OPTIONS = List.of("-Drig.", "-Dfabric.", "-javaagent");
    private static final List<String> ASSET_OPTIONS = List.of("--assetIndex", "--assetsDir");
    private static final int JOIN_TICKS = 3000;
    private static final int ASK_EVERY = 10;
    private static final int SETTLE_TICKS = 40;
    private static final int LIMIT_SECONDS = 420;

    private final Process process;

    private PlainGame(Process process) {
        this.process = process;
    }

    public static PlainGame join(Rig rig, PaperServer server) {
        Process process;
        Path folder = Path.of("").toAbsolutePath().resolveSibling(FOLDER);
        try {
            process = launch(rig, folder);
        } catch (IOException e) {
            throw new RigFailure("The plain game could not be started", e);
        }
        PlainGame game = new PlainGame(process);
        for (int waited = 0; waited <= JOIN_TICKS; waited += ASK_EVERY) {
            if ("true".equals(server.player(NAME).get("online"))) {
                rig.ticks(SETTLE_TICKS);
                return game;
            }
            if (!process.isAlive()) {
                throw new RigFailure("The plain game ended before it joined. Its words are in "
                    + folder.resolve("output.log"));
            }
            rig.ticks(ASK_EVERY);
        }
        game.close();
        throw new RigFailure("The plain game did not join within " + JOIN_TICKS + " ticks");
    }

    // The words this game was started with less everything of the mod loader. The plain game
    // takes its assets from where this one does and joins the server as soon as it is up.
    private static Process launch(Rig rig, Path folder) throws IOException {
        Path home = Path.of("").toAbsolutePath();
        Files.createDirectories(folder);
        for (String file : SHARED_FILES) {
            Files.copy(home.resolve(file), folder.resolve(file), StandardCopyOption.REPLACE_EXISTING);
        }
        List<String> words = new ArrayList<>();
        for (String option : ManagementFactory.getRuntimeMXBean().getInputArguments()) {
            if (DROPPED_OPTIONS.stream().noneMatch(option::startsWith)) {
                words.add(option);
            }
        }
        words.add("-D" + PlainGameMain.PARENT_PROPERTY + "=" + ProcessHandle.current().pid());
        words.add("-D" + PlainGameMain.LIMIT_PROPERTY + "=" + LIMIT_SECONDS);
        words.add("-cp");
        words.add(classPath());
        words.add(MAIN);
        words.addAll(List.of("--version", "rig", "--accessToken", "0", "--username", NAME, "--width", "480",
            "--height", "270", "--gameDir", folder.toString(), "--quickPlayMultiplayer", PaperServer.address()));
        words.addAll(assetWords());
        Path file = folder.resolve("launch.args");
        Files.write(file, words.stream().map(PlainGame::quoted).toList());
        Process process = new ProcessBuilder(ProcessHandle.current().info().command().orElseThrow(), "@" + file)
            .directory(folder.toFile()).redirectErrorStream(true)
            .redirectOutput(folder.resolve("output.log").toFile()).start();
        Path id = rig.results().out().resolve("plain").resolve("pid.txt");
        Files.createDirectories(id.getParent());
        Files.writeString(id, Long.toString(process.pid()));
        return process;
    }

    // A mod loader that found the rig as a mod file keeps it off the class path.
    private static String classPath() {
        List<String> entries = new ArrayList<>(List.of(System.getProperty("java.class.path")));
        for (Path own : FabricLoader.getInstance().getModContainer(RIG_MOD).orElseThrow().getOrigin().getPaths()) {
            entries.add(own.toString());
        }
        return String.join(File.pathSeparator, entries);
    }

    private static List<String> assetWords() {
        String[] started = FabricLoader.getInstance().getLaunchArguments(false);
        List<String> words = new ArrayList<>();
        for (int i = 0; i + 1 < started.length; i++) {
            if (ASSET_OPTIONS.contains(started[i])) {
                words.addAll(List.of(started[i], started[i + 1]));
            }
        }
        if (words.isEmpty()) {
            throw new RigFailure("This game was started without a word on where its assets are");
        }
        return words;
    }

    private static String quoted(String word) {
        return '"' + word.replace("\\", "\\\\").replace("\"", "\\\"") + '"';
    }

    @Override
    public void close() {
        process.destroyForcibly();
    }
}
