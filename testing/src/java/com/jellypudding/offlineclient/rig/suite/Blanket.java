package com.jellypudding.offlineclient.rig.suite;

import com.jellypudding.offlineclient.rig.core.Case;
import com.jellypudding.offlineclient.rig.core.Rig;
import com.jellypudding.offlineclient.rig.core.RigClock;
import com.jellypudding.offlineclient.rig.core.Stage;
import com.jellypudding.offlineclient.rig.duo.Duo;
import com.jellypudding.offlineclient.rig.duo.PaperServer;
import net.minecraft.client.gui.screens.worldselection.WorldCreationUiState;

import java.util.List;
import java.util.function.Consumer;

// The ground of a blanket run. Such a run plays a case for every module there is on a flat world
// of its own or on a plain Paper server.
final class Blanket {

    private static final WorldCreationUiState.SelectedGameMode CREATIVE =
        WorldCreationUiState.SelectedGameMode.CREATIVE;
    // Five times the pace of the game. No blanket case measures time.
    private static final float HURRY = 5;
    private static final String SURVIVAL = "survival";
    private static final int SMALL_WIDTH = 480;
    private static final int SMALL_HEIGHT = 270;

    private Blanket() {
    }

    // A flat world that ticks faster than the game's own pace for as long as the cases take.
    static void inSinglePlayer(Rig rig, Consumer<Stage> cases) {
        rig.openWorld(CREATIVE);
        rig.local().hurry(HURRY);
        try {
            cases.accept(new Stage(rig));
        } finally {
            RigClock.set(RigClock.NORMAL);
            rig.closeWorld();
        }
    }

    // The same drawn small. No case of such a run looks at a frame and a small one keeps the
    // load on the machine low.
    static void unwatched(Rig rig, Consumer<Stage> cases) {
        int[] size = rig.ask(mc -> new int[] {mc.getWindow().getWidth(), mc.getWindow().getHeight()});
        inSinglePlayer(rig, stage -> {
            rig.frames().drawAt(SMALL_WIDTH, SMALL_HEIGHT);
            try {
                cases.accept(stage);
            } finally {
                rig.frames().drawAt(size[0], size[1]);
            }
        });
    }

    // Survival with the kit and two mobs gives a module something to work on.
    static void play(Rig rig, String suite, Stage stage, List<Case> cases) {
        rig.world().gameMode(SURVIVAL);
        for (Case each : cases) {
            stage.reset(true);
            run(rig, suite, stage, each, SURVIVAL);
        }
    }

    // A case that lost the world gets a new one before the next case runs.
    static void run(Rig rig, String suite, Stage stage, Case each, String mode) {
        rig.run(suite, each);
        if (!stage.worldStands()) {
            renew(rig, stage, mode);
        }
    }

    // A fresh flat world at the same pace in place of one that was lost or left.
    static void renew(Rig rig, Stage stage, String mode) {
        stage.reopen(CREATIVE);
        rig.local().hurry(HURRY);
        rig.world().gameMode(mode);
    }

    // Both players on a plain Paper server. A case reaches the server through the holder it was
    // made with.
    static void onServer(Rig rig, String suite, List<Case> cases, Duo[] server) {
        Duo duo = Duo.open(rig, PaperServer.Setup.plain());
        server[0] = duo;
        try {
            Stage stage = new Stage(rig);
            for (Case each : cases) {
                rig.run(suite, duo.beside(each), () -> {
                    if (!stage.worldStands()) {
                        duo.rejoin();
                    }
                    duo.partnerBack();
                    stage.reset(true);
                    duo.partnerHome();
                    duo.server().resetTallies();
                });
            }
        } finally {
            duo.close();
        }
    }
}
