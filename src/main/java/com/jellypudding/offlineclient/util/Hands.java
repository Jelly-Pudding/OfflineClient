package com.jellypudding.offlineclient.util;

import com.jellypudding.offlineclient.OfflineClient;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.component.DataComponents;

// Whether something else has a claim on the player's hands. A module that works on the world
// takes a hotbar slot or a turn or the use key and waits whilst this says they are taken.
public final class Hands {

    private Hands() {
    }

    // True whilst a feeder eats or ShulkerPacker moves stacks or a combat module has something to
    // fight or the player uses an item or has no use of the hands at all.
    public static boolean taken() {
        LocalPlayer player = OfflineClient.MC.player;
        return tied() || slotsTaken() || Modules.fighting() || player != null && player.isUsingItem();
    }

    // True whilst the player lies dead or looks on as a spectator. Neither can hit or use or dig
    // and the plain game sends the server nothing of the kind from one.
    public static boolean tied() {
        LocalPlayer player = OfflineClient.MC.player;
        return player != null && (player.isDeadOrDying() || player.isSpectator());
    }

    // True whilst a feeder eats or ShulkerPacker moves stacks. A change of slot ends a meal from
    // the main hand and a Paper server ends a meal from either hand when a click on a block comes
    // in. The packer counts on the stacks staying put. A module that works on through a fight asks
    // this.
    public static boolean slotsTaken() {
        return Feeding.busy(null) || Modules.packing();
    }

    // The same and also whilst the player eats or drinks by hand. Scaffold and Staircase ask this.
    // They lay the way under the player and can hold it until the meal is down. A shield or a bow
    // in use never ends by itself and nothing waits for one.
    public static boolean slotsTakenOrEating() {
        LocalPlayer player = OfflineClient.MC.player;
        return slotsTaken() || player != null && player.isUsingItem()
            && player.getUseItem().has(DataComponents.CONSUMABLE);
    }
}
