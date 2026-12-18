package com.jellypudding.offlineclient.mixin;

import com.jellypudding.offlineclient.modules.render.BetterTooltips;
import com.jellypudding.offlineclient.util.Modules;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.inventory.IconRadioButton;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(IconRadioButton.class)
public abstract class IconRadioButtonMixin {

    @Shadow
    @Final
    private IconRadioButton.Icon icon;

    // A stonecutter recipe builds its tooltip from lines that have lost the stack.
    @Inject(method = "extractTooltipForNextRenderPass(Lnet/minecraft/client/gui/GuiGraphicsExtractor;)V",
        at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/components/inventory/IconRadioButton;setTooltip("
                + "Lnet/minecraft/client/gui/components/Tooltip;)V"))
    private void beforeIconTooltip(GuiGraphicsExtractor graphics, CallbackInfo ci) {
        BetterTooltips tooltips = Modules.get(BetterTooltips.class);
        if (tooltips != null && icon instanceof IconRadioButton.ItemIcon(ItemStack stack)) {
            tooltips.setHovered(stack);
        }
    }
}
