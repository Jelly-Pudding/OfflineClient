package com.jellypudding.offlineclient.modules.player;

import com.jellypudding.offlineclient.event.Subscribe;
import com.jellypudding.offlineclient.event.events.TickEvent;
import com.jellypudding.offlineclient.module.Category;
import com.jellypudding.offlineclient.module.Module;
import com.jellypudding.offlineclient.setting.EnumSetting;
import com.jellypudding.offlineclient.setting.KeybindSetting;
import com.jellypudding.offlineclient.setting.NumberSetting;
import com.jellypudding.offlineclient.util.RotationManager;
import com.jellypudding.offlineclient.util.RotationPriority;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;

// A block that turns by the look of whoever places it goes down by the look the server holds.
// Stairs and observers follow that look and pistons and dispensers face against it.
public final class Rotation extends Module {

    public enum Lock { OFF, FIXED, SNAP }

    public enum Facing {
        OFF(null), NORTH(Direction.NORTH), EAST(Direction.EAST), SOUTH(Direction.SOUTH), WEST(Direction.WEST),
        UP(Direction.UP), DOWN(Direction.DOWN);

        private final Direction way;

        Facing(Direction way) {
            this.way = way;
        }
    }

    public enum Motion { INSTANT, LINEAR, EASE }

    private final EnumSetting<Lock> yawLock = new EnumSetting<>("Yaw",
        "How the yaw is held.", Lock.FIXED)
        .describe(Lock.OFF, "The yaw is left alone.")
        .describe(Lock.FIXED, "Holds the yaw at the angle below.")
        .describe(Lock.SNAP, "Rounds the yaw to the selected increment.");
    private final NumberSetting yaw = new NumberSetting("Yaw angle",
        "Degrees to hold the yaw at.", 0, -180, 180, 5, "°")
        .under(yawLock, Lock.FIXED);
    private final EnumSetting<Lock> pitchLock = new EnumSetting<>("Pitch",
        "How the pitch is held.", Lock.FIXED)
        .describe(Lock.OFF, "The pitch is left alone.")
        .describe(Lock.FIXED, "Holds the pitch at the angle below.")
        .describe(Lock.SNAP, "Rounds the pitch to the selected increment.");
    private final NumberSetting pitch = new NumberSetting("Pitch angle",
        "Degrees to hold the pitch at. Down is positive.", 0, -90, 90, 5, "°")
        .under(pitchLock, Lock.FIXED);
    private final NumberSetting yawSnap = new NumberSetting("Yaw increment",
        "Step between horizontal snap positions.", 45, 1, 180, 1, "°").max(180).under(yawLock, Lock.SNAP);
    private final NumberSetting pitchSnap = new NumberSetting("Pitch increment",
        "Step between vertical snap positions.", 30, 1, 90, 1, "°").max(90).under(pitchLock, Lock.SNAP);
    private final EnumSetting<Motion> motion = new EnumSetting<>("View motion",
        "How the camera moves to the chosen angles.", Motion.INSTANT);
    private final NumberSetting yawRate = new NumberSetting("Yaw speed",
        "Maximum horizontal degrees per tick.", 30, 0.5, 180, 0.5, "°/tick").max(180)
        .under(motion, () -> !motion.is(Motion.INSTANT) && !yawLock.is(Lock.OFF));
    private final NumberSetting pitchRate = new NumberSetting("Pitch speed",
        "Maximum vertical degrees per tick.", 20, 0.5, 180, 0.5, "°/tick").max(180)
        .under(motion, () -> !motion.is(Motion.INSTANT) && !pitchLock.is(Lock.OFF));
    private final NumberSetting easing = new NumberSetting("Easing",
        "Fraction of the distance covered each tick, limited by speed.", 35, 1, 100, 1, "%")
        .max(100).under(motion, Motion.EASE);
    private final NumberSetting tolerance = new NumberSetting("Finish within",
        "Finish the last part of a turn when this close.", 0.1, 0, 5, 0.1, "°")
        .max(5).under(motion, Motion.EASE);
    private final KeybindSetting release = new KeybindSetting("Free view key",
        "Temporarily release both camera locks while held.", KeybindSetting.UNBOUND);

    private final EnumSetting<Facing> facing = new EnumSetting<>("Place facing",
        "The way the server takes you to look whilst your view stays free. A block that turns by your"
            + " look is placed as if you looked that way.", Facing.OFF);
    private final KeybindSetting facingKey = new KeybindSetting("Facing key",
        "Looks that way whilst held. With no key set you look that way all the time.", KeybindSetting.UNBOUND)
        .under(facing, () -> !facing.is(Facing.OFF));

    public Rotation() {
        super("Rotation", "Locks your view to a chosen angle or places blocks as if you looked a chosen way.",
            Category.PLAYER);
        addSettings(yawLock, yaw, yawSnap, pitchLock, pitch, pitchSnap,
            motion, yawRate, pitchRate, easing, tolerance, release, facing, facingKey);
        searchTags("yaw lock", "pitch lock", "look lock", "block rotation", "redstone placement");
    }

    @Override
    protected void onEnable() {
        apply();
    }

    @Subscribe
    private void onTick(TickEvent event) {
        apply();
    }

    private void apply() {
        if (!inGame()) {
            return;
        }
        if (release.isBound() && release.isHeld()) {
            return;
        }
        float horizontal = mc.player.getYRot();
        float vertical = mc.player.getXRot();
        if (!yawLock.is(Lock.OFF)) {
            setYaw(nextYaw(horizontal));
        }
        if (!pitchLock.is(Lock.OFF)) {
            mc.player.setXRot(nextPitch(vertical));
        }
        faceServer();
    }

    private float approach(float from, float target, float speed, boolean wrap) {
        return approach(from, target, speed, wrap, motion.getValue(), easing.getFloat(), tolerance.getFloat());
    }

    static float approach(float from, float target, float speed, boolean wrap, Motion mode, float ease, float tolerance) {
        if (mode == Motion.INSTANT) {
            return target;
        }
        float delta = wrap ? Mth.wrapDegrees(target - from) : target - from;
        if (mode == Motion.EASE && Math.abs(delta) > tolerance) {
            delta *= ease / 100;
        }
        float applied = from + Math.clamp(delta, -speed, speed);
        return wrap ? applied : Math.clamp(applied, -90f, 90f);
    }

    private float nextYaw(float from) {
        float target = yawLock.is(Lock.SNAP) ? snap(from, yawSnap.getFloat()) : yaw.getFloat();
        return approach(from, target, yawRate.getFloat(), true);
    }

    private float nextPitch(float from) {
        float target = pitchLock.is(Lock.SNAP) ? snap(from, pitchSnap.getFloat()) : pitch.getFloat();
        return approach(from, Math.clamp(target, -90f, 90f), pitchRate.getFloat(), false);
    }

    public String preview() {
        if (!inGame()) {
            return "Open a world for a camera preview";
        }
        float x = mc.player.getYRot();
        float y = mc.player.getXRot();
        if (release.isBound() && release.isHeld()) {
            return "Camera released by the free view key";
        }
        float nextYaw = yawLock.is(Lock.OFF) ? x : nextYaw(x);
        float nextPitch = pitchLock.is(Lock.OFF) ? y : nextPitch(y);
        return "Next tick   Yaw " + Math.round(Mth.wrapDegrees(x)) + " -> " + Math.round(Mth.wrapDegrees(nextYaw))
            + "   Pitch " + Math.round(y) + " -> " + Math.round(nextPitch);
    }

    // Straight up or down keeps the yaw of the view.
    private void faceServer() {
        Direction way = facing.getValue().way;
        if (way == null || facingKey.isBound() && !(facingKey.isHeld() && mc.gui.screen() == null)) {
            return;
        }
        float yaw = way.getAxis().isVertical() ? mc.player.getYRot() : way.toYRot();
        RotationManager.requestExact(yaw, -way.getStepY() * RotationManager.STRAIGHT_DOWN, RotationPriority.PLACE);
    }

    private void setYaw(float angle) {
        mc.player.setYRot(angle);
        mc.player.yHeadRot = angle;
        mc.player.yBodyRot = angle;
    }

    private static float snap(float angle, float step) {
        return Math.round(angle / step) * step;
    }
}
