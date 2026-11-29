package com.jellypudding.offlineclient.rig;

import com.jellypudding.offlineclient.rig.duo.LocalServices;
import net.fabricmc.loader.api.entrypoint.PreLaunchEntrypoint;

// The game reads where its account services are as it starts. An online run names the rig's own
// stand in before that. The game of the second player is told of the same one as it is started.
public final class OnlineStart implements PreLaunchEntrypoint {

    @Override
    public void onPreLaunch() {
        if (RigConfig.online() && !RigConfig.partner()) {
            System.setProperty(LocalServices.ADDRESS_PROPERTY, LocalServices.start().address());
        }
    }
}
