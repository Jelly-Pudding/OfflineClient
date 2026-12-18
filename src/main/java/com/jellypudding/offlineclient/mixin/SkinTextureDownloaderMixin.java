package com.jellypudding.offlineclient.mixin;

import com.jellypudding.offlineclient.command.commands.SaveSkinCommand;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.renderer.texture.SkinTextureDownloader;
import net.minecraft.core.ClientAsset;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.concurrent.CompletableFuture;

@Mixin(SkinTextureDownloader.class)
public abstract class SkinTextureDownloaderMixin {

    // The game closes these pixels after the upload. SaveSkinCommand writes them to a file later.
    @Inject(
        method = "registerTextureInManager(Lnet/minecraft/core/ClientAsset$Texture;Lcom/mojang/blaze3d/platform/NativeImage;)Ljava/util/concurrent/CompletableFuture;",
        at = @At("HEAD"))
    private void onRegisterTexture(ClientAsset.Texture texture, NativeImage pixels,
                                   CallbackInfoReturnable<CompletableFuture<ClientAsset.Texture>> cir) {
        SaveSkinCommand.keep(texture.texturePath(), pixels);
    }
}
