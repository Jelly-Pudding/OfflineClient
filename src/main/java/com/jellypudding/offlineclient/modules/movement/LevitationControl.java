package com.jellypudding.offlineclient.modules.movement;

import com.jellypudding.offlineclient.event.Subscribe;
import com.jellypudding.offlineclient.event.events.TickEvent;
import com.jellypudding.offlineclient.module.Category;
import com.jellypudding.offlineclient.module.Module;
import com.jellypudding.offlineclient.modules.render.Freecam;
import com.jellypudding.offlineclient.setting.BoolSetting;
import com.jellypudding.offlineclient.setting.NumberSetting;
import com.jellypudding.offlineclient.util.Modules;
import com.jellypudding.offlineclient.util.MovementUtil;
import net.minecraft.SharedConstants;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.phys.Vec3;

// A server neither kicks a levitating player for flying nor counts a fall against them. The
// height is theirs to choose for as long as the effect lasts.
public final class LevitationControl extends Module {

    private final NumberSetting rise = new NumberSetting("Rise speed",
        "Blocks a second you climb whilst you hold jump.", 5, 0.5, 20, 0.5, " bps").min(0);
    private final NumberSetting sink = new NumberSetting("Sink speed",
        "Blocks a second you drop whilst you hold sneak.", 5, 0.5, 20, 0.5, " bps").min(0);
    private final BoolSetting hover = new BoolSetting("Hover",
        "Holds your height whilst you press neither key. Off lets the levitation lift you as it would.", true);

    public LevitationControl() {
        super("LevitationControl", "Lets you rise and sink as you please whilst you levitate.", Category.MOVEMENT);
        addSettings(rise, sink, hover);
        searchTags("levitation", "shulker", "float", "levitation fly");
    }

    // The game works out the pull of the levitation after each move. A speed set before the
    // move is the speed the player moves at.
    @Subscribe
    private void onTick(TickEvent event) {
        if (!mc.player.hasEffect(MobEffects.LEVITATION) || !MovementUtil.inPlainAir(mc.player)) {
            return;
        }
        // The keys fly the camera whilst Freecam is on.
        boolean steered = !Modules.enabled(Freecam.class);
        boolean up = steered && mc.options.keyJump.isDown();
        boolean down = steered && mc.options.keyShift.isDown();
        if (up == down && !hover.isOn()) {
            return;
        }
        double speed = up == down ? 0 : up ? rise.getValue() : -sink.getValue();
        Vec3 velocity = mc.player.getDeltaMovement();
        mc.player.setDeltaMovement(velocity.x, speed / SharedConstants.TICKS_PER_SECOND, velocity.z);
    }
}
