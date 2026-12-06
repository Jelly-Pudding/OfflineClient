package com.jellypudding.offlineclient.rig.mixin;

import com.jellypudding.offlineclient.rig.core.Heard;
import com.jellypudding.offlineclient.rig.core.JoinGap;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.game.ClientboundCooldownPacket;
import net.minecraft.network.protocol.game.ClientboundLoginPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// Lets the rig know how far the game has got with what a server sent.
@Mixin(ClientPacketListener.class)
public abstract class ClientPacketListenerMixin {

    // The network thread leaves the handler by an exception. Only the game's own thread reaches the end.
    @Inject(method = "handleItemCooldown", at = @At("TAIL"))
    private void rigHeard(ClientboundCooldownPacket packet, CallbackInfo ci) {
        Heard.took(packet.cooldownGroup());
    }

    @Inject(method = "handleLogin", at = @At("TAIL"))
    private void rigJoined(ClientboundLoginPacket packet, CallbackInfo ci) {
        Heard.joined();
    }

    // The first thing the game does with the player it has just made. The id comes a few lines on.
    @Inject(method = "handleLogin", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/client/player/LocalPlayer;setYRot(F)V"))
    private void rigMadePlayer(ClientboundLoginPacket packet, CallbackInfo ci) {
        JoinGap.reached(packet.playerId());
    }
}
