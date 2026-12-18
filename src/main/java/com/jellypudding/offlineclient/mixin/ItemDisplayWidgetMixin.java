package com.jellypudding.offlineclient.mixin;

import com.jellypudding.offlineclient.modules.render.BetterTooltips;
import com.jellypudding.offlineclient.util.Modules;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.ItemDisplayWidget;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ItemDisplayWidget.class)
public abstract class ItemDisplayWidgetMixin {

    @Shadow
    @Final
    private ItemStack itemStack;

    // The tooltip is built from lines that have lost the stack. BetterTooltips takes it here.
    @Inject(method = "extractTooltipForNextRenderPass(Lnet/minecraft/client/gui/GuiGraphicsExtractor;)V",
        at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/components/ItemDisplayWidget;setTooltip("
                + "Lnet/minecraft/client/gui/components/Tooltip;)V"))
    private void beforeItemTooltip(GuiGraphicsExtractor graphics, CallbackInfo ci) {
        BetterTooltips tooltips = Modules.get(BetterTooltips.class);
        if (tooltips != null) {
            tooltips.setHovered(itemStack);
        }
    }
}
