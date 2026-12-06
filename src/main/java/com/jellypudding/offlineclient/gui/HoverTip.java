package com.jellypudding.offlineclient.gui;

import com.jellypudding.offlineclient.util.InputUtil;
import com.jellypudding.offlineclient.util.RenderUtil;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;

import java.util.List;
import java.util.Objects;

// The help that stands beside the pointer. A press of a mouse button puts it away. It comes back
// once no button is down and the pointer is over something that says something else. A click
// that opens a row would otherwise leave the help lying over what it has just opened.
final class HoverTip {

    private static final int WIDTH = 170;

    private String text;
    // What the help said when it was put away. Null whilst it may show.
    private String hushed;
    private int pressesSeen = InputUtil.buttonPresses();

    private String wrappedFor;
    private Font wrappedWith;
    private List<String> lines = List.of();

    // Every frame starts with nothing to say.
    void clear() {
        text = null;
    }

    void say(String text) {
        this.text = text;
    }

    void render(GuiGraphicsExtractor context, Font font, int mouseX, int mouseY, int viewWidth, int viewHeight) {
        int presses = InputUtil.buttonPresses();
        if (presses != pressesSeen || InputUtil.anyButtonDown()) {
            pressesSeen = presses;
            hushed = text;
        } else if (!Objects.equals(text, hushed)) {
            hushed = null;
        }
        if (hushed != null || text == null || text.isEmpty()) {
            return;
        }
        if (!text.equals(wrappedFor) || font != wrappedWith) {
            wrappedFor = text;
            wrappedWith = font;
            lines = RenderUtil.wrap(font, text, WIDTH);
        }
        RenderUtil.tooltip(context, font, lines, mouseX, mouseY, viewWidth, viewHeight, GuiTheme.bgTooltip(),
            GuiTheme.text());
    }
}
