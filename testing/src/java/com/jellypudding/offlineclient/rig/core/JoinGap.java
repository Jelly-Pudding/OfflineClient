package com.jellypudding.offlineclient.rig.core;

import java.util.function.IntConsumer;

// The moment of a join in which the game has made the player and not yet given it the id the
// server sent. Packets come in on another thread all the while. A case leaves here what it wants
// done in that moment and the rig's mixin calls for it from inside the join.
public final class JoinGap {

    private static volatile IntConsumer waiting;

    private JoinGap() {
    }

    // The task is handed the id the join is about to give the player. It runs once.
    public static void arm(IntConsumer task) {
        waiting = task;
    }

    public static void reached(int playerId) {
        IntConsumer task = waiting;
        waiting = null;
        if (task != null) {
            task.accept(playerId);
        }
    }
}
