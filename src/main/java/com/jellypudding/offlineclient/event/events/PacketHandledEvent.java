package com.jellypudding.offlineclient.event.events;

import com.jellypudding.offlineclient.event.UncancellableEvent;
import net.minecraft.network.protocol.Packet;

// Fired on the game thread once the game has handled a packet. The world then shows what the
// packet changed. PacketReceiveEvent comes sooner on the network thread before any of it shows.
public final class PacketHandledEvent extends UncancellableEvent {

    private final Packet<?> packet;

    public PacketHandledEvent(Packet<?> packet) {
        this.packet = packet;
    }

    public Packet<?> getPacket() {
        return packet;
    }
}
