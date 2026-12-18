package com.jellypudding.offlineclient.mixin;

import com.jellypudding.offlineclient.modules.render.XRay;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.vertex.SectionBufferBuilder;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(SectionBufferBuilder.class)
public abstract class SectionBufferBuilderMixin {

    // The colour of a face is written one byte up and its alpha lands under the shade that is
    // written next. Written from the byte below it keeps the alpha TerrainAlpha has the shader read.
    @WrapOperation(
        method = "addQuad(Lnet/minecraft/client/resources/model/geometry/BakedQuad;FFFIIJ)V",
        at = @At(value = "INVOKE", target = "Lorg/lwjgl/system/MemoryUtil;memPutInt(JI)V", ordinal = 1))
    private void onFaceColor(long address, int abgr, Operation<Void> original) {
        original.call(address - 1, abgr << Byte.SIZE | XRay.faceAlpha());
    }
}
