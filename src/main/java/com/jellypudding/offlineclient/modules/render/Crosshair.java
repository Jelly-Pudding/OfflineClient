package com.jellypudding.offlineclient.modules.render;

import com.jellypudding.offlineclient.module.Category;
import com.jellypudding.offlineclient.module.Module;
import com.jellypudding.offlineclient.setting.BoolSetting;
import com.jellypudding.offlineclient.setting.ColorSetting;
import com.jellypudding.offlineclient.setting.NumberSetting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.phys.HitResult;

import java.util.ArrayList;
import java.util.List;

// HudMixin draws this in place of the game's own crosshair. The attack indicator under it stays.
public final class Crosshair extends Module {

    private static final int EDGE = 0xFF000000;

    private record Bar(int left, int top, int right, int bottom) {
    }

    private final NumberSetting length = new NumberSetting("Length",
        "How long each arm is.", 6, 0, 30, 1, " px");
    private final NumberSetting gap = new NumberSetting("Gap",
        "How far from the middle each arm starts.", 3, 0, 20, 1, " px");
    private final NumberSetting thickness = new NumberSetting("Thickness",
        "How thick the arms and the dot are.", 2, 1, 10, 1, " px");
    private final BoolSetting topArm = new BoolSetting("Top arm",
        "Draws the arm that points up. Off leaves a T.", true);
    private final BoolSetting dot = new BoolSetting("Dot",
        "Adds a dot in the middle.", false);
    private final BoolSetting outline = new BoolSetting("Outline",
        "Edges the crosshair in black. It then shows against any ground.", true);
    private final ColorSetting color = new ColorSetting("Colour",
        "Colour of the crosshair.", 0, 0f, 1f, false);
    private final BoolSetting onTarget = new BoolSetting("Mark targets",
        "Changes the colour whilst the crosshair is on something you can hit.", true);
    private final ColorSetting targetColor = new ColorSetting("Target colour",
        "Colour whilst the crosshair is on a target.", 0, 1f, 1f, false).under(onTarget);

    public Crosshair() {
        super("Crosshair", "Draws a crosshair you shape yourself in place of the game's own.", Category.RENDER);
        addSettings(length, gap, thickness, topArm, dot, outline, color, onTarget, targetColor);
        searchTags("custom crosshair", "aim", "reticle");
    }

    // Drawn in the pixels of the window. A pixel of the interface is too coarse for a thin line.
    public void draw(GuiGraphicsExtractor context) {
        float scale = mc.getWindow().getGuiScale();
        int thick = thickness.getInt();
        List<Bar> bars = bars((mc.getWindow().getWidth() - thick) / 2, (mc.getWindow().getHeight() - thick) / 2, thick);
        context.pose().pushMatrix();
        context.pose().scale(1 / scale, 1 / scale);
        if (outline.isOn()) {
            for (Bar bar : bars) {
                context.fill(bar.left - 1, bar.top - 1, bar.right + 1, bar.bottom + 1, EDGE);
            }
            context.guiRenderState.up();
        }
        boolean aimed = mc.hitResult != null && mc.hitResult.getType() == HitResult.Type.ENTITY;
        int tint = onTarget.isOn() && aimed ? targetColor.getColor() : color.getColor();
        for (Bar bar : bars) {
            context.fill(bar.left, bar.top, bar.right, bar.bottom, tint);
        }
        context.pose().popMatrix();
    }

    // The square of one thickness in the middle of the window is at x and y.
    private List<Bar> bars(int x, int y, int thick) {
        int near = gap.getInt();
        int far = near + length.getInt();
        List<Bar> bars = new ArrayList<>();
        if (far > near) {
            bars.add(new Bar(x - far, y, x - near, y + thick));
            bars.add(new Bar(x + thick + near, y, x + thick + far, y + thick));
            bars.add(new Bar(x, y + thick + near, x + thick, y + thick + far));
            if (topArm.isOn()) {
                bars.add(new Bar(x, y - far, x + thick, y - near));
            }
        }
        if (dot.isOn()) {
            bars.add(new Bar(x, y, x + thick, y + thick));
        }
        return bars;
    }
}
