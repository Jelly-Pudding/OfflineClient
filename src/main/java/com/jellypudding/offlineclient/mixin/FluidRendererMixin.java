package com.jellypudding.offlineclient.mixin;

import com.jellypudding.offlineclient.modules.render.Ambience;
import com.jellypudding.offlineclient.modules.render.XRay;
import com.jellypudding.offlineclient.util.Modules;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.block.FluidRenderer;
import net.minecraft.client.renderer.chunk.ChunkSectionLayer;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// XRay hooks for water and lava plus the Ambience lava tint.
@Mixin(FluidRenderer.class)
public abstract class FluidRendererMixin {

    @Unique
    private static final ThreadLocal<Boolean> OFFLINECLIENT_LAVA =
        ThreadLocal.withInitial(() -> false);

    @Inject(
        method = "tesselate(Lnet/minecraft/client/renderer/block/BlockAndTintGetter;Lnet/minecraft/core/BlockPos;Lnet/minecraft/client/renderer/block/FluidRenderer$Output;Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/world/level/material/FluidState;)V",
        at = @At("HEAD"),
        cancellable = true)
    private void onTesselate(BlockAndTintGetter level, BlockPos pos, FluidRenderer.Output output,
                             BlockState blockState, FluidState fluidState, CallbackInfo ci) {
        Ambience ambience = Modules.get(Ambience.class);
        OFFLINECLIENT_LAVA.set(ambience != null && ambience.paintsLava()
            && fluidState.is(FluidTags.LAVA));
        int alpha = XRay.meshAlphaFor(level, fluidState.createLegacyBlock(), null);
        XRay.setMeshAlpha(alpha);
        if (alpha == 0) {
            ci.cancel();
        }
    }

    // A wanted fluid keeps its faces against hidden blocks.
    @WrapOperation(
        method = "tesselate(Lnet/minecraft/client/renderer/block/BlockAndTintGetter;Lnet/minecraft/core/BlockPos;Lnet/minecraft/client/renderer/block/FluidRenderer$Output;Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/world/level/material/FluidState;)V",
        at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/block/FluidRenderer;isFaceOccludedByNeighbor(Lnet/minecraft/core/Direction;FLnet/minecraft/world/level/block/state/BlockState;)Z"))
    private boolean onFaceOccluded(Direction side, float height, BlockState neighborState,
                                   Operation<Boolean> original, BlockAndTintGetter level, BlockPos pos,
                                   FluidRenderer.Output output, BlockState blockState, FluidState fluidState) {
        boolean occluded = original.call(side, height, neighborState);
        if (!occluded) {
            return false;
        }
        XRay xray = Modules.active(XRay.class);
        if (xray == null) {
            return true;
        }
        if (!xray.isVisible(fluidState.createLegacyBlock().getBlock())) {
            return true;
        }
        return xray.isVisible(neighborState.getBlock());
    }

    // The shade of a face is no longer part of its colour. Painted lava takes none.
    @WrapOperation(
        method = "addFace",
        at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/block/FluidRenderer$Output;put(Lnet/minecraft/client/renderer/chunk/ChunkSectionLayer;FFFLnet/minecraft/client/resources/model/geometry/BakedQuad;III)V"))
    private void onFaceColor(FluidRenderer.Output output, ChunkSectionLayer layer, float x, float y, float z,
                             BakedQuad quad, int color, int brightness, int lightCoords, Operation<Void> original) {
        if (OFFLINECLIENT_LAVA.get()) {
            Ambience ambience = Modules.get(Ambience.class);
            if (ambience != null) {
                color = ambience.lavaColor();
                brightness = 255;
            }
        }
        original.call(output, layer, x, y, z, quad, color, brightness, lightCoords);
    }
}
