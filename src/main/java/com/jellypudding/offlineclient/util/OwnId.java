package com.jellypudding.offlineclient.util;

import com.jellypudding.offlineclient.event.Subscribe;
import com.jellypudding.offlineclient.event.events.PacketReceiveEvent;
import net.minecraft.network.protocol.game.ClientboundLoginPacket;

// The entity id the server gave you. Whatever reads packets on the network thread asks here.
// The player itself has no id for a moment whilst a join makes it and the game throws when it is
// asked for one then. A respawn keeps the id.
public final class OwnId {

    public static final OwnId INSTANCE = new OwnId();

    // Nought until the first join. No entity has that id.
    private volatile int id;

    private OwnId() {
    }

    public static boolean is(int entityId) {
        return entityId == INSTANCE.id;
    }

    @Subscribe
    private void onPacketReceive(PacketReceiveEvent event) {
        if (event.getPacket() instanceof ClientboundLoginPacket login) {
            id = login.playerId();
        }
    }
}
