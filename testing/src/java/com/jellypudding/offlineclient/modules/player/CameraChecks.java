package com.jellypudding.offlineclient.modules.player;

import com.jellypudding.offlineclient.modules.player.Rotation.Motion;
import com.jellypudding.offlineclient.rig.core.Rig;

public final class CameraChecks {
    private CameraChecks() {
    }

    public static void verify(Rig rig) {
        rig.expect(Rotation.approach(179, -179, 1, true, Motion.LINEAR, 50, 0) == 180, "Long way round");
        rig.expect(Rotation.approach(-179, 179, 1, true, Motion.LINEAR, 50, 0) == -180, "Long reverse turn");
        rig.expect(Rotation.approach(30, 30, 1, true, Motion.EASE, 50, 0) == 30, "Moved at rest");
        rig.expect(Rotation.approach(0, 60, 90, false, Motion.EASE, 50, 0) == 30, "Wrong easing");
        rig.expect(Rotation.approach(89, 90, 20, false, Motion.EASE, 10, 1) == 90, "Missed tolerance");
        rig.expect(Rotation.approach(70, 110, 60, false, Motion.LINEAR, 50, 1) == 90, "Pitch escaped");
        rig.expect(Rotation.approach(30, -150, 1, true, Motion.INSTANT, 50, 0) == -150, "Instant lock changed");
    }
}
