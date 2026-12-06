package com.jellypudding.offlineclient.rig.core;

import com.jellypudding.offlineclient.OfflineClient;
import com.jellypudding.offlineclient.event.Subscribe;
import com.jellypudding.offlineclient.event.events.PacketReceiveEvent;
import net.minecraft.network.protocol.Packet;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.function.Predicate;

// Tells when the network thread of the game has read a packet. The game takes its packets into
// the world as a frame begins. A case holds the game short of its next tick and a packet read
// meanwhile is still waiting when that tick runs.
public final class Incoming {

    private static final long LIMIT_MS = 5000;

    private final String kind;
    private final Predicate<Packet<?>> wanted;
    private final CountDownLatch read = new CountDownLatch(1);

    private Incoming(String kind, Predicate<Packet<?>> wanted) {
        this.kind = kind;
        this.wanted = wanted;
    }

    public static Incoming of(Class<? extends Packet<?>> kind) {
        return of(kind, packet -> true);
    }

    public static <T extends Packet<?>> Incoming of(Class<T> kind, Predicate<T> wanted) {
        Incoming incoming = new Incoming(kind.getSimpleName(),
            packet -> kind.isInstance(packet) && wanted.test(kind.cast(packet)));
        OfflineClient.INSTANCE.getEventBus().register(incoming);
        return incoming;
    }

    // Last of all. Every module has seen the packet by then.
    @Subscribe(priority = Subscribe.LAST)
    private void onPacket(PacketReceiveEvent event) {
        if (wanted.test(event.getPacket())) {
            read.countDown();
        }
    }

    // Waits without a tick of the game.
    public void await() {
        try {
            if (!read.await(LIMIT_MS, TimeUnit.MILLISECONDS)) {
                throw new RigFailure("The game read no " + kind + " in " + LIMIT_MS + " ms");
            }
        } catch (InterruptedException stopped) {
            Thread.currentThread().interrupt();
            throw new RigFailure("The wait for a " + kind + " was cut short");
        } finally {
            OfflineClient.INSTANCE.getEventBus().unregister(this);
        }
    }
}
