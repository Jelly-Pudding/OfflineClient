package com.jellypudding.offlineclient.modules.combat;

import com.jellypudding.offlineclient.event.Subscribe;
import com.jellypudding.offlineclient.event.events.LeftClickEvent;
import com.jellypudding.offlineclient.module.Category;
import com.jellypudding.offlineclient.module.Module;
import com.jellypudding.offlineclient.setting.BoolSetting;
import com.jellypudding.offlineclient.util.SwingMode;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.AttackRange;
import net.minecraft.world.phys.HitResult;

// A click on thin air starts the attack cooldown again twice over. The game does it on this
// side and the punch it sends has the server do the same. The click is only dropped once every
// other module has had its chance to take it.
public final class NoMissCooldown extends Module {

    private final BoolSetting showSwing = new BoolSetting("Show swing",
        "Still swings your arm on your own screen.", true);

    public NoMissCooldown() {
        super("NoMissCooldown", "Drops a click that would hit nothing and your attack cooldown keeps its charge."
            + " A plugin that acts on a swing at thin air no longer sees one.", Category.COMBAT);
        addSettings(showSwing);
        searchTags("no miss delay", "anti miss", "miss cooldown", "attack cooldown");
    }

    @Subscribe(priority = Subscribe.LAST)
    private void onLeftClick(LeftClickEvent event) {
        if (!inGame() || !misses(mc.hitResult)) {
            return;
        }
        event.cancel();
        if (showSwing.isOn()) {
            SwingMode.swingHit();
        }
    }

    // A spear lunges whatever the crosshair is on. An entity past the reach of the held weapon
    // is a miss like any other.
    private boolean misses(HitResult target) {
        ItemStack held = mc.player.getMainHandItem();
        if (target == null || mc.gameMode.isSpectator() || held.has(DataComponents.PIERCING_WEAPON)) {
            return false;
        }
        if (target.getType() == HitResult.Type.MISS) {
            return true;
        }
        AttackRange reach = held.get(DataComponents.ATTACK_RANGE);
        return target.getType() == HitResult.Type.ENTITY && reach != null
            && !reach.isInRange(mc.player, target.getLocation());
    }
}
