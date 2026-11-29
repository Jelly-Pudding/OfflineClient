package com.jellypudding.offlineclient.rig.suite;

import com.jellypudding.offlineclient.rig.core.Case;
import net.minecraft.core.BlockPos;

import java.util.Map;

// A suite whose cases the Guard suite plays again on a server that runs an anti cheat.
interface Guarded {

    void standOn(BlockPos home);

    // The plays an anti cheat has a say in.
    Map<String, Case.Body> servedPlays();
}
