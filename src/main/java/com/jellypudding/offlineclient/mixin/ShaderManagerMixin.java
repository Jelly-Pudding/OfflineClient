package com.jellypudding.offlineclient.mixin;

import com.jellypudding.offlineclient.render.TerrainAlpha;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.client.renderer.ShaderManager;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ShaderManager.class)
public abstract class ShaderManagerMixin {

    @ModifyExpressionValue(method = "loadShader", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/server/packs/resources/Resource;readAllAsString()Ljava/lang/String;"))
    private static String onShaderRead(String source, Identifier location) {
        return TerrainAlpha.teach(location, source);
    }
}
