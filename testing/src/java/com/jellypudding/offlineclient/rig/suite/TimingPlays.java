package com.jellypudding.offlineclient.rig.suite;

import com.jellypudding.offlineclient.rig.core.Incoming;
import com.jellypudding.offlineclient.rig.core.Rig;
import com.jellypudding.offlineclient.rig.core.RigClock;
import com.jellypudding.offlineclient.rig.core.World;
import com.jellypudding.offlineclient.rig.duo.Duo;
import net.minecraft.core.BlockPos;
import net.minecraft.network.protocol.game.ClientboundBlockUpdatePacket;

import java.util.Map;

// What a packet shows that the game reads just before a tick. The game takes its packets into the
// world once as a frame begins. A slow frame runs two ticks or more and takes none between them.
// Only a server that is a program of its own sends whilst the game stands still.
final class TimingPlays {

    private static final String MODULE = "BlockESP";
    private static final String WATCHED = "diamond_ore";
    private static final BlockPos SPOT = new BlockPos(0, -60, -3);
    private static final int FIND_TICKS = 100;
    private static final int SETTLE_TICKS = 20;

    private TimingPlays() {
    }

    static void addTo(Map<String, ServerSuite.Play> plays) {
        plays.put("BlockESP forgets a block the server takes away just before a tick",
            (rig, duo) -> takenAway(rig, duo, false));
        plays.put("BlockESP forgets a block the server takes away just before a frame of two ticks",
            (rig, duo) -> takenAway(rig, duo, true));
    }

    private static void takenAway(Rig rig, Duo duo, boolean twoTicks) {
        rig.client().enable(MODULE);
        rig.ticks(SETTLE_TICKS);
        int before = shown(rig);
        duo.world().setBlock(SPOT, WATCHED);
        Props.await(rig, "BlockESP to find the block", FIND_TICKS, () -> shown(rig) == before + 1);
        Incoming news = Incoming.of(ClientboundBlockUpdatePacket.class, update -> update.getPos().equals(SPOT));
        duo.server().type("setblock " + World.at(SPOT) + " air");
        news.await();
        if (twoTicks) {
            RigClock.twoTicksNext();
        }
        rig.ticks(SETTLE_TICKS);
        rig.expect(shown(rig) == before, "BlockESP still counts the block the server took away");
    }

    private static int shown(Rig rig) {
        String count = rig.client().module(MODULE).getSuffix();
        return count == null ? 0 : Integer.parseInt(count);
    }
}
