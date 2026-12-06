package com.jellypudding.offlineclient.rig.mixin;

import com.jellypudding.offlineclient.rig.core.RigClock;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

// Lets the rig shorten the time a tick of the test game takes and run two ticks in one frame.
@Mixin(Minecraft.class)
public abstract class MinecraftMixin {

    @Shadow
    public abstract void tick();

    @Inject(method = "getTickTargetMillis", at = @At("RETURN"), cancellable = true)
    private void rigHurries(float defaultMillis, CallbackInfoReturnable<Float> cir) {
        if (RigClock.speed() != RigClock.NORMAL) {
            cir.setReturnValue(cir.getReturnValueF() / RigClock.speed());
        }
    }

    // A frame of the game runs every tick it owes one after another and takes no packet between
    // them. The test library lets a frame run one tick. A case asks here for a second.
    @Inject(method = "runTick", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Minecraft;tick()V",
        shift = At.Shift.AFTER))
    private void rigSecondTick(boolean advanceGameTime, CallbackInfo ci) {
        if (RigClock.takeSecondTick()) {
            tick();
        }
    }
}
