package com.jellypudding.offlineclient.mixin;

import com.jellypudding.offlineclient.OfflineClient;
import com.jellypudding.offlineclient.modules.combat.AimAssist;
import com.jellypudding.offlineclient.modules.movement.ElytraFly;
import com.jellypudding.offlineclient.modules.render.AspectRatio;
import com.jellypudding.offlineclient.modules.render.CameraTweaks;
import com.jellypudding.offlineclient.modules.render.FreeLook;
import com.jellypudding.offlineclient.modules.render.Freecam;
import com.jellypudding.offlineclient.modules.render.NoRender;
import com.jellypudding.offlineclient.modules.render.WallHack;
import com.jellypudding.offlineclient.modules.render.XRay;
import com.jellypudding.offlineclient.modules.render.Zoom;
import com.jellypudding.offlineclient.util.AwayView;
import com.jellypudding.offlineclient.util.Modules;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Camera.class)
public abstract class CameraMixin {

    @Shadow
    private boolean detached;

    @Shadow
    protected abstract void setPosition(Vec3 pos);

    @Shadow
    protected abstract void setRotation(float yaw, float pitch);

    // The world and the hand each read the field of view. One ease a frame keeps them level.
    // AimAssist turns the view here after the mouse and before the frame reads the angle.
    @Inject(method = "update(Lnet/minecraft/client/DeltaTracker;)V", at = @At("HEAD"))
    private void onCameraUpdate(DeltaTracker deltaTracker, CallbackInfo ci) {
        Zoom zoom = Modules.get(Zoom.class);
        if (zoom != null) {
            zoom.advance();
        }
        AimAssist aim = Modules.active(AimAssist.class);
        if (aim != null) {
            aim.onFrame(deltaTracker);
        }
    }

    // FreeLook lends its look angles to the camera entity for the alignment call.
    @Inject(method = "update(Lnet/minecraft/client/DeltaTracker;)V",
        at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/Camera;alignWithEntity(F)V"))
    private void beforeAlignWithEntity(DeltaTracker deltaTracker, CallbackInfo ci) {
        FreeLook freeLook = Modules.get(FreeLook.class);
        if (freeLook != null) {
            freeLook.applyRotation();
        }
    }

    @Inject(method = "update(Lnet/minecraft/client/DeltaTracker;)V",
        at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/Camera;alignWithEntity(F)V",
            shift = At.Shift.AFTER))
    private void afterAlignWithEntity(DeltaTracker deltaTracker, CallbackInfo ci) {
        FreeLook freeLook = Modules.get(FreeLook.class);
        if (freeLook != null) {
            freeLook.restoreRotation();
        }
        AwayView view = AwayView.active();
        if (view == null) {
            return;
        }
        detached = true;
        float partialTicks = deltaTracker.getGameTimeDeltaPartialTick(true);
        setPosition(view.getCamPos(partialTicks));
        setRotation(view.getCamYaw(), view.getCamPitch());
    }

    // Vanilla skips chunk sections that are boxed in by solid ground.
    @Inject(method = "extractRenderState(Lnet/minecraft/client/renderer/state/level/CameraRenderState;Lnet/minecraft/client/DeltaTracker;)V",
        at = @At("RETURN"))
    private void onExtractRenderState(CameraRenderState state, DeltaTracker deltaTracker,
                                      CallbackInfo ci) {
        WallHack wallHack = Modules.get(WallHack.class);
        NoRender noRender = Modules.get(NoRender.class);
        if (Modules.enabled(XRay.class) || (wallHack != null && wallHack.showsHiddenChunks())
            || (noRender != null && noRender.skipsCaveCulling())) {
            state.smartCull = false;
        }
    }

    // Vanilla stops its effects from widening the view past this. A wider view set with the fov
    // command stands.
    @ModifyExpressionValue(method = "calculateFov(F)F",
        at = @At(value = "CONSTANT", args = "floatValue=" + Camera.MAX_FOV))
    private float onWidestFov(float vanilla) {
        return Math.max(vanilla, OfflineClient.MC.options.fov().get());
    }

    @ModifyReturnValue(method = {"calculateFov(F)F", "calculateHudFov(F)F"}, at = @At("RETURN"))
    private float onCalculateFov(float original) {
        Zoom zoom = Modules.get(Zoom.class);
        return zoom == null ? original : zoom.applyZoom(original);
    }

    // The FOV effects option scales the zoom of speed and of water and lava and of dying. Freecam's
    // Still view and ElytraFly's Bounce hold the first two at nought.
    @ModifyArg(method = "tickFov()V",
        at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/player/AbstractClientPlayer;getFieldOfViewModifier(ZF)F"),
        index = 1)
    private float onSpeedFovScale(float scale) {
        return offlineclient$fovScale(scale);
    }

    // The matrix of the world only ever divides the width by the height.
    @ModifyVariable(method = "setupPerspective(FFFFF)V", at = @At("HEAD"), argsOnly = true, ordinal = 3)
    private float onPerspectiveWidth(float width, float zNear, float zFar, float fov, float sameWidth, float height) {
        return AspectRatio.widthFor(width, height);
    }

    // What lies outside this view is never drawn. It has to be as wide as the picture.
    @ModifyArg(method = "createCullFrustum()Lnet/minecraft/client/renderer/culling/Frustum;",
        at = @At(value = "INVOKE", target = "Lorg/joml/Matrix4f;perspective(FFFFZ)Lorg/joml/Matrix4f;", remap = false),
        index = 1)
    private float onCullingRatio(float ratio) {
        return AspectRatio.of(ratio);
    }

    @ModifyArg(method = "modifyFovBasedOnDeathOrFluid(FF)F",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/util/Mth;lerp(FFF)F", ordinal = 1),
        index = 0)
    private float onFluidFovScale(float scale) {
        return offlineclient$fovScale(scale);
    }

    @Unique
    private static float offlineclient$fovScale(float scale) {
        Freecam freecam = Modules.get(Freecam.class);
        ElytraFly elytraFly = Modules.get(ElytraFly.class);
        boolean still = freecam != null && freecam.holdsViewStill()
            || elytraFly != null && elytraFly.holdsFovStill();
        return still ? 0 : scale;
    }

    // The distance vanilla wants before it walks the ray out and shortens it.
    @ModifyVariable(method = "getMaxZoom(F)F", at = @At("HEAD"), argsOnly = true)
    private float onWantedZoom(float wanted) {
        CameraTweaks tweaks = Modules.get(CameraTweaks.class);
        return tweaks == null ? wanted : tweaks.adjustDistance(wanted);
    }

    // No clip returns the wanted distance whole and skips the ray walk.
    @Inject(method = "getMaxZoom(F)F", at = @At("HEAD"), cancellable = true)
    private void onGetMaxZoom(float wanted, CallbackInfoReturnable<Float> cir) {
        CameraTweaks tweaks = Modules.get(CameraTweaks.class);
        if (tweaks != null && tweaks.passesThroughWalls()) {
            cir.setReturnValue(tweaks.adjustDistance(wanted));
        }
    }
}
