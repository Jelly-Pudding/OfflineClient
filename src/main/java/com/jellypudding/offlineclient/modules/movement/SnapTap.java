package com.jellypudding.offlineclient.modules.movement;

import com.jellypudding.offlineclient.event.Subscribe;
import com.jellypudding.offlineclient.event.events.TickEvent;
import com.jellypudding.offlineclient.module.Category;
import com.jellypudding.offlineclient.module.Module;
import com.jellypudding.offlineclient.setting.BoolSetting;
import com.jellypudding.offlineclient.util.InputUtil;
import com.jellypudding.offlineclient.util.Modules;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Options;

import java.util.function.Function;

// The game adds two opposite keys up to standing still. Here the key that went down last moves
// the player and the other waits until it is let go.
public final class SnapTap extends Module {

    private static final class Pair {

        // Looked up at each use. Modules are built before the game options exist.
        private final Function<Options, KeyMapping> first;
        private final Function<Options, KeyMapping> second;
        private boolean firstWas;
        private boolean secondWas;
        private boolean secondLast;
        // The key held up whilst its opposite counts.
        private KeyMapping muted;

        private Pair(Function<Options, KeyMapping> first, Function<Options, KeyMapping> second) {
            this.first = first;
            this.second = second;
        }

        private void tick(Options options, boolean watched) {
            KeyMapping one = first.apply(options);
            KeyMapping other = second.apply(options);
            boolean oneHeld = InputUtil.physicallyHeld(one);
            boolean otherHeld = InputUtil.physicallyHeld(other);
            if (oneHeld && !firstWas) {
                secondLast = false;
            }
            if (otherHeld && !secondWas) {
                secondLast = true;
            }
            firstWas = oneHeld;
            secondWas = otherHeld;
            KeyMapping loser = watched && oneHeld && otherHeld ? (secondLast ? one : other) : null;
            if (muted != null && muted != loser) {
                InputUtil.release(muted);
            }
            if (loser != null) {
                InputUtil.setHeld(loser, false);
            }
            muted = loser;
        }

        // A screen that takes the keyboard lets every key go by itself.
        private void forget(boolean restore) {
            if (restore && muted != null) {
                InputUtil.release(muted);
            }
            muted = null;
            firstWas = false;
            secondWas = false;
        }
    }

    private final BoolSetting sideways = new BoolSetting("Left and right",
        "The last pressed of your left and right keys wins.", true);
    private final BoolSetting lengthways = new BoolSetting("Forward and back",
        "The last pressed of your forward and back keys wins.", true);

    private final Pair strafe = new Pair(options -> options.keyLeft, options -> options.keyRight);
    private final Pair walk = new Pair(options -> options.keyUp, options -> options.keyDown);

    public SnapTap() {
        super("SnapTap", "Lets the movement key you pressed last win whilst you hold two that pull opposite ways.",
            Category.MOVEMENT);
        addSettings(sideways, lengthways);
        searchTags("socd", "null binds", "last key wins", "counter strafe");
    }

    @Override
    protected void onDisable() {
        boolean steering = Modules.keysSteer();
        strafe.forget(steering);
        walk.forget(steering);
    }

    @Subscribe
    private void onTick(TickEvent event) {
        if (!Modules.keysSteer()) {
            strafe.forget(false);
            walk.forget(false);
            return;
        }
        strafe.tick(mc.options, sideways.isOn());
        walk.tick(mc.options, lengthways.isOn());
    }
}
