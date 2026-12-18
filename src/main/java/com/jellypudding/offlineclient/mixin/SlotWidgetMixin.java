package com.jellypudding.offlineclient.mixin;

import com.jellypudding.offlineclient.modules.hunting.MapArt;
import com.jellypudding.offlineclient.modules.misc.Conceal;
import com.jellypudding.offlineclient.modules.player.LootList;
import com.jellypudding.offlineclient.modules.player.MenuTools;
import com.jellypudding.offlineclient.modules.render.BetterTooltips;
import com.jellypudding.offlineclient.modules.render.ItemHighlight;
import com.jellypudding.offlineclient.util.Modules;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.inventory.SlotWidget;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.Slot;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(SlotWidget.class)
public abstract class SlotWidgetMixin extends AbstractWidget {

    @Unique
    private static final int SLOT_NUMBER_COLOR = 0xFFFFFF55;

    private SlotWidgetMixin(int x, int y, int width, int height, Component message) {
        super(x, y, width, height, message);
    }

    @Shadow
    @Final
    private Slot slot;

    @Shadow
    @Final
    private Font font;

    @Shadow
    @Final
    protected Minecraft minecraft;

    // The paint goes down before the item and sits under it. The LootList row under the
    // pointer paints its slot over ItemHighlight's colour and that over MapArt's.
    @Inject(method = "extractWidgetRenderState(Lnet/minecraft/client/gui/GuiGraphicsExtractor;)V",
        at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/components/inventory/SlotWidget;extractSlotHighlight("
                + "Lnet/minecraft/client/gui/GuiGraphicsExtractor;Lnet/minecraft/resources/Identifier;)V",
            ordinal = 0, shift = At.Shift.AFTER))
    private void onExtractSlot(GuiGraphicsExtractor graphics, CallbackInfo ci) {
        if (Conceal.hides(Conceal.Part.SCREENS)) {
            return;
        }
        LootList list = Modules.get(LootList.class);
        ItemHighlight highlight = Modules.get(ItemHighlight.class);
        int color = list == null ? 0 : list.paintFor(slot);
        if (color == 0 && highlight != null) {
            color = highlight.colorFor(slot.getItem());
        }
        MapArt maps = Modules.get(MapArt.class);
        if (color == 0 && maps != null) {
            color = maps.duplicateColor(minecraft.player.containerMenu, slot.getItem());
        }
        if (color != 0) {
            graphics.fill(getX() + 1, getY() + 1, getX() + 17, getY() + 17, color);
        }
    }

    // A slot's tooltip is built from lines that have lost the stack. BetterTooltips takes it here
    // where the tooltip is about to be set.
    @Inject(method = "extractTooltipForNextRenderPass(Lnet/minecraft/client/gui/GuiGraphicsExtractor;)V",
        at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/components/inventory/SlotWidget;updateTooltip()V"))
    private void beforeSlotTooltip(GuiGraphicsExtractor graphics, CallbackInfo ci) {
        BetterTooltips tooltips = Modules.get(BetterTooltips.class);
        if (tooltips != null) {
            tooltips.setHovered(slot.getItem());
        }
    }

    @Inject(method = "extractWidgetRenderState(Lnet/minecraft/client/gui/GuiGraphicsExtractor;)V", at = @At("RETURN"))
    private void afterExtractSlot(GuiGraphicsExtractor graphics, CallbackInfo ci) {
        MenuTools tools = Modules.get(MenuTools.class);
        if (tools != null && tools.showsSlotNumbers() && slot.isActive() && !Conceal.hides(Conceal.Part.SCREENS)) {
            graphics.text(font, String.valueOf(slot.index), getX() + 1, getY() + 1, SLOT_NUMBER_COLOR, true);
        }
    }
}
