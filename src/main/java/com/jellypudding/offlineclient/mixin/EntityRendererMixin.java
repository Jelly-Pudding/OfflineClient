package com.jellypudding.offlineclient.mixin;

import com.jellypudding.offlineclient.mixinterface.IRenderState;
import com.jellypudding.offlineclient.modules.misc.FakePlayer;
import com.jellypudding.offlineclient.modules.misc.Inspector;
import com.jellypudding.offlineclient.modules.render.Chams;
import com.jellypudding.offlineclient.modules.render.Esp;
import com.jellypudding.offlineclient.modules.render.Nametags;
import com.jellypudding.offlineclient.modules.render.NoRender;
import com.jellypudding.offlineclient.modules.render.TrueSight;
import com.jellypudding.offlineclient.util.EntityUtil;
import com.jellypudding.offlineclient.util.Modules;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityAttachment;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(EntityRenderer.class)
public abstract class EntityRendererMixin {

    // The Blink copy would fill the screen whilst you still stand where it was made.
    @Inject(
        method = "shouldRender(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/client/renderer/culling/Frustum;DDDF)Z",
        at = @At("HEAD"), cancellable = true)
    private void onShouldRender(Entity entity, Frustum frustum, double x, double y, double z,
                                float partialTicks, CallbackInfoReturnable<Boolean> cir) {
        if (entity instanceof FakePlayer.Body body && body.hidesFrom(x, y, z)) {
            cir.setReturnValue(false);
            return;
        }
        NoRender noRender = Modules.get(NoRender.class);
        if (noRender != null && noRender.hidesEntity(entity)) {
            cir.setReturnValue(false);
        }
    }

    @Inject(
        method = "extractRenderState(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/client/renderer/entity/state/EntityRenderState;F)V",
        at = @At("TAIL"))
    private void onExtractRenderState(Entity entity, EntityRenderState state,
                                      float partialTicks, CallbackInfo ci) {
        // Render states are pooled and still carry last frame's flags.
        IRenderState extra = (IRenderState) state;
        extra.offlineclient$clear();

        Esp esp = Modules.get(Esp.class);
        if (esp != null && esp.shouldGlow(entity)) {
            state.outlineColor = esp.glowColor(entity);
        }

        Inspector inspector = Modules.get(Inspector.class);
        if (inspector != null && inspector.glows(entity)) {
            state.outlineColor = inspector.markColour();
        }

        Chams chams = Modules.get(Chams.class);
        if (chams != null && chams.applies(entity)) {
            extra.offlineclient$setChams(chams.throughWalls());
            extra.offlineclient$setFlat(chams.flat(entity));
            extra.offlineclient$setPicture(chams.picture(entity));
            extra.offlineclient$setTint(chams.tintFor(entity));
        }

        TrueSight trueSight = Modules.get(TrueSight.class);
        if (trueSight != null && trueSight.applies(entity)) {
            extra.offlineclient$setForceVisible(true);
            extra.offlineclient$setTint(trueSight.tint());
        }

        NoRender noRender = Modules.get(NoRender.class);
        Nametags nametags = Modules.get(Nametags.class);
        if (noRender != null && noRender.hidesNametags() || nametags != null && nametags.tags(entity, partialTicks)) {
            state.nameTag = null;
        }
        // The vanilla tag over a head carries whatever the server wrote there.
        if (state.nameTag != null) {
            state.nameTag = EntityUtil.displayed(state.nameTag);
        }
        Component crowd = noRender == null ? null : noRender.crowdLabel(entity, state.distanceToCameraSq);
        if (crowd != null) {
            state.nameTag = crowd;
            state.nameTagAttachment = entity.getAttachments().getNullable(EntityAttachment.NAME_TAG, 0,
                entity.getYRot(partialTicks));
        }
    }
}
