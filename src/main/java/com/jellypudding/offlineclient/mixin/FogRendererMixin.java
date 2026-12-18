package com.jellypudding.offlineclient.mixin;

import com.jellypudding.offlineclient.modules.render.Ambience;
import com.jellypudding.offlineclient.modules.render.ClearView;
import com.jellypudding.offlineclient.util.Modules;
import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.fog.FogData;
import net.minecraft.client.renderer.fog.FogRenderer;
import net.minecraft.util.ARGB;
import net.minecraft.world.level.material.FogType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(FogRenderer.class)
public class FogRendererMixin {

    // Far past any render distance. Nothing inside the world ever fades.
    @Unique
    private static final float OFFLINECLIENT_FAR = 1.0E7f;

    @Inject(method = "setupFog", at = @At("RETURN"))
    private void onSetupFog(Camera camera, int renderDistance, DeltaTracker deltaTracker,
                            float skyDarken, ClientLevel level, boolean bossFog,
                            CallbackInfoReturnable<FogData> cir) {
        FogData data = cir.getReturnValue();
        // The fog bands and the colour the frame is cleared with both read this one colour.
        Ambience ambience = Modules.get(Ambience.class);
        if (ambience != null && ambience.paintsFog()) {
            data.color = ARGB.vector4fFromARGB32(ARGB.opaque(ambience.fogColor()));
        }
        ClearView clearView = Modules.active(ClearView.class);
        if (clearView == null) {
            return;
        }
        // The blue underwater is mostly the short water fog. Pushing it away clears the tint.
        boolean underwater = clearView.blocksWater() && camera.getFogType() == FogType.WATER;
        if (!clearView.blocksFog() && !underwater) {
            return;
        }
        data.environmentalStart = OFFLINECLIENT_FAR;
        data.environmentalEnd = OFFLINECLIENT_FAR;
        data.renderDistanceStart = OFFLINECLIENT_FAR;
        data.renderDistanceEnd = OFFLINECLIENT_FAR;
        data.skyEnd = OFFLINECLIENT_FAR;
        data.cloudEnd = OFFLINECLIENT_FAR;
    }
}
