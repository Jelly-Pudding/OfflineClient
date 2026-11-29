package com.jellypudding.offlineclient.modules.player;

import com.jellypudding.offlineclient.event.Subscribe;
import com.jellypudding.offlineclient.event.events.PacketReceiveEvent;
import com.jellypudding.offlineclient.event.events.PacketSendEvent;
import com.jellypudding.offlineclient.event.events.TickEvent;
import com.jellypudding.offlineclient.module.Category;
import com.jellypudding.offlineclient.module.Module;
import com.jellypudding.offlineclient.util.ServerInfo;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.protocol.game.ClientboundSetHeldSlotPacket;
import net.minecraft.network.protocol.game.ServerboundPickItemFromBlockPacket;
import net.minecraft.network.protocol.game.ServerboundPickItemFromEntityPacket;
import net.minecraft.network.protocol.game.ServerboundSetCarriedItemPacket;

public final class NoSlotSwitch extends Module {

    // The server answers a join and a picked block with a slot the player asked for. An answer
    // this soon after either is let through.
    private static final int ASKED_TICKS = 20;

    // Both are read on the network thread.
    private volatile int ticks;
    private volatile int pickAnsweredBy;

    public NoSlotSwitch() {
        super("NoSlotSwitch", "Keeps the slot you hold when the server tries to change it.", Category.PLAYER);
        searchTags("no slot set", "no server slot", "held slot", "hotbar");
    }

    @Subscribe
    private void onTick(TickEvent event) {
        ticks++;
    }

    @Subscribe
    private void onPacketSend(PacketSendEvent event) {
        if (event.getPacket() instanceof ServerboundPickItemFromBlockPacket
            || event.getPacket() instanceof ServerboundPickItemFromEntityPacket) {
            pickAnsweredBy = ticks + Math.max(ASKED_TICKS, ServerInfo.answerTicks());
        }
    }

    // Fired on the network thread. The server holds to its own choice until it hears the slot again.
    @Subscribe
    private void onPacketReceive(PacketReceiveEvent event) {
        if (event.getPacket() instanceof ClientboundSetHeldSlotPacket && !asked()) {
            event.cancel();
            mc.schedule(this::tellSlot);
        }
    }

    private boolean asked() {
        LocalPlayer player = mc.player;
        return player == null || player.tickCount < ASKED_TICKS || ticks < pickAnsweredBy;
    }

    private void tellSlot() {
        if (inGame()) {
            mc.player.connection.send(new ServerboundSetCarriedItemPacket(mc.player.getInventory().getSelectedSlot()));
        }
    }
}
