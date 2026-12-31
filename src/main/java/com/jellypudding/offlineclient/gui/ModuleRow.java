package com.jellypudding.offlineclient.gui;

import com.jellypudding.offlineclient.module.Module;
import com.jellypudding.offlineclient.render.ClientFonts;
import com.jellypudding.offlineclient.util.InputUtil;
import com.jellypudding.offlineclient.util.RenderUtil;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;

import java.util.List;

public final class ModuleRow {

    static final int ARROW_ZONE = 14;
    // The arrow keeps clear of a scroll bar over the end of the row and of the strip beside the
    // bar that a press takes for the bar.
    private static final int ARROW_INSET = 11;
    private static final int STAR_ZONE = 12;
    private static final int NAME_INSET = 7;

    private final Module module;
    private final SettingWidget.Host host;
    private boolean expanded;

    private int x;
    private int y;
    private int width = GuiTheme.PANEL_WIDTH;

    private boolean placed;
    private boolean hoverActive = true;

    private float hoverFade;
    private long lastFrame;

    private final SettingWidget.Drag drag = new SettingWidget.Drag();

    public ModuleRow(Module module, SettingWidget.Host host) {
        this.module = module;
        this.host = host;
    }

    public Module getModule() {
        return module;
    }

    public boolean isExpanded() {
        return expanded;
    }

    public void setExpanded(boolean expanded) {
        this.expanded = expanded;
    }

    public static int totalHeight(List<ModuleRow> rows, int width) {
        int total = 0;
        for (ModuleRow row : rows) {
            total += row.getHeight(width);
        }
        return total;
    }

    public static void renderAll(GuiGraphicsExtractor context, List<ModuleRow> rows, int x, int viewTop,
                                 int view, int width, int offset, int mouseX, int mouseY) {
        boolean inView = SettingWidget.isOver(mouseX, mouseY, x, viewTop, width, view);
        int rowY = viewTop - offset;
        for (ModuleRow row : rows) {
            int rowH = row.getHeight(width);
            row.place(x, rowY, width, mouseX, mouseY, inView);
            if (rowY + rowH > viewTop && rowY < viewTop + view) {
                row.render(context, mouseX, mouseY);
            }
            rowY += rowH;
        }
    }

    // The settings under a row stop short of the scroll bar. The row itself runs under it.
    static int blockWidth(int rowWidth) {
        return rowWidth - GuiTheme.SCROLL_GUTTER;
    }

    public int getHeight(int rowWidth) {
        if (!expanded) {
            return GuiTheme.rowHeight();
        }
        return GuiTheme.rowHeight() + SettingWidget.blockHeight(SettingBlock.of(module), blockWidth(rowWidth), host);
    }

    private void place(int x, int y, int width, int mouseX, int mouseY, boolean hoverAllowed) {
        this.x = x;
        this.y = y;
        this.width = width;
        this.hoverActive = hoverAllowed;
        this.placed = true;
        fadeHover(hoverAllowed
            && SettingWidget.isOver(mouseX, mouseY, x, y, width, GuiTheme.rowHeight()));
    }

    private void render(GuiGraphicsExtractor context, int mouseX, int mouseY) {
        Font font = ClientFonts.gui();
        int w = width;
        // The last pixel of the row pitch is the rule between rows.
        int h = GuiTheme.rowHeight() - 1;

        boolean hovered = hoverActive
            && SettingWidget.isOver(mouseX, mouseY, x, y, w, GuiTheme.rowHeight());

        boolean on = module.isEnabled();
        context.fill(x, y, x + w, y + h, GuiTheme.rowFill(on, hoverFade));
        context.fill(x, y + h, x + w, y + GuiTheme.rowHeight(), GuiTheme.RULE);

        context.guiRenderState.up();
        if (on) {
            context.fill(x, y, x + 2, y + h, GuiTheme.accent());
        }
        boolean starred = Favourites.has(module);
        boolean starShown = starred || hovered;
        SettingBlock block = SettingBlock.of(module);
        int changed = ResetMarks.shownChanges(block);
        // A fixed inset keeps the name still when the accent bar appears. Only a star that stays
        // takes room from the name. The one a pointer brings lies over the end of a long name.
        int nameRight = starred ? starX() : x + w - ARROW_ZONE;
        context.enableScissor(x, y, starShown ? starX() : nameRight, y + h);
        renderName(context, font, module.getName(), x + NAME_INSET, nameRight, GuiTheme.textY(y, h),
            on ? GuiTheme.text() : GuiTheme.textDim(), changed > 0);
        context.disableScissor();
        renderArrow(context, x + w, y, h, expanded,
            expanded ? GuiTheme.accentText() : hovered ? GuiTheme.text() : GuiTheme.scrollThumb());

        boolean overStar = hovered && mouseX >= starX() && mouseX < starX() + STAR_ZONE;
        if (starShown) {
            RenderUtil.star(context, starX() + 1, y + (h - RenderUtil.STAR_SIZE) / 2,
                starred ? GuiTheme.STAR : (overStar ? GuiTheme.text() : GuiTheme.textFaint()),
                starred);
        }

        if (hovered) {
            host.setTooltip(overStar
                ? (starred ? "Take out of your favourites" : "Add to your favourites")
                : ResetMarks.withCount(module.getDescription(), changed));
        }

        if (expanded) {
            int blockW = blockWidth(w);
            drag.follow(SettingWidget.blockContentX(x), SettingWidget.blockContentWidth(blockW), mouseX, mouseY);
            SettingWidget.renderBlock(context, block, x, y + GuiTheme.rowHeight(), blockW,
                mouseX, mouseY, hoverActive, host);
        }
    }

    private int starX() {
        return x + width - ARROW_ZONE - STAR_ZONE;
    }

    // The name of a row and the mark of a change behind it. The mark gives way before the name is
    // cut short.
    static void renderName(GuiGraphicsExtractor context, Font font, String name, int left, int right, int textY,
                           int colour, boolean changed) {
        String shown = SettingWidget.trimEnd(font, name, right - left);
        int end = left + font.width(shown);
        context.text(font, shown, left, textY, colour, false);
        if (changed && end + ResetMarks.MARK_ROOM <= right) {
            ResetMarks.headerMark(context, end, textY);
        }
    }

    static void renderArrow(GuiGraphicsExtractor context, int rowRight, int y, int h, boolean open, int colour) {
        RenderUtil.chevron(context, rowRight - ARROW_INSET, y + (h - RenderUtil.CHEVRON_HEIGHT) / 2, !open, colour);
    }

    private void fadeHover(boolean hovered) {
        long now = System.currentTimeMillis();
        float delta = lastFrame == 0 ? 0.05f : Math.min(0.1f, (now - lastFrame) / 1000f);
        lastFrame = now;
        float step = GuiTheme.hoverStep(delta);
        hoverFade = hovered ? Math.min(1f, hoverFade + step) : Math.max(0f, hoverFade - step);
    }

    // A module with no toggle opens its settings on any click.
    static void clickModule(Module module, int button, boolean onStar, boolean onArrow,
                            Runnable openSettings) {
        if (InputUtil.isLeft(button) && onStar) {
            Favourites.toggle(module);
        } else {
            clickRow(button, onArrow || !module.isTogglable(), module::toggle, openSettings);
        }
    }

    static void clickRow(int button, boolean onArrow, Runnable flip, Runnable openSettings) {
        if (InputUtil.isRight(button) || (InputUtil.isLeft(button) && onArrow)) {
            openSettings.run();
        } else if (InputUtil.isLeft(button)) {
            flip.run();
        }
    }

    public boolean mouseClicked(double mx, double my, int button) {
        if (!placed) {
            return false;
        }
        if (SettingWidget.isOver(mx, my, x, y, width, GuiTheme.rowHeight())) {
            clickModule(module, button, mx >= starX() && mx < starX() + STAR_ZONE, mx >= x + width - ARROW_ZONE,
                () -> expanded = !expanded);
            return true;
        }
        if (!expanded) {
            return false;
        }
        return SettingWidget.clickBlock(SettingBlock.of(module), mx, my, x, y + GuiTheme.rowHeight(),
            blockWidth(width), button, host, drag);
    }

    public void mouseReleased() {
        drag.release();
    }

    public void cancelDrag() {
        drag.cancel();
    }
}
