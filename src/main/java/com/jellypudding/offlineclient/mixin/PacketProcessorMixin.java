package com.jellypudding.offlineclient.mixin;

import com.jellypudding.offlineclient.OfflineClient;
import com.jellypudding.offlineclient.util.PacketUtil;
import net.minecraft.network.protocol.Packet;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// A packet the network thread handed on to the thread that handles it.
@Mixin(targets = "net.minecraft.network.PacketProcessor$ListenerAndPacket")
public abstract class PacketProcessorMixin {

    @Shadow
    @Final
    private Packet<?> packet;

    // The server of a single player world handles its own packets the same way on its own thread.
    @Inject(method = "handle", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/network/protocol/Packet;handle(Lnet/minecraft/network/PacketListener;)V",
        shift = At.Shift.AFTER))
    private void onHandled(CallbackInfo ci) {
        if (OfflineClient.MC.isSameThread()) {
            PacketUtil.handled(packet);
        }
    }
}
