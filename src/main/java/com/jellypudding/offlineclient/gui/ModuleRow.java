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
    private final SettingsCard card;

    private int x;
    private int y;
    private int width = GuiTheme.PANEL_WIDTH;

    private boolean placed;
    private boolean hoverActive = true;

    private float hoverFade;
    private long lastFrame;

    public ModuleRow(Module module, SettingWidget.Host host, SettingsCard card) {
        this.module = module;
        this.host = host;
        this.card = card;
    }

    public static int totalHeight(List<ModuleRow> rows) {
        return rows.size() * GuiTheme.ROW_HEIGHT;
    }

    public static void renderAll(GuiGraphicsExtractor context, List<ModuleRow> rows, int x, int viewTop,
                                 int view, int width, int offset, int mouseX, int mouseY) {
        boolean inView = SettingWidget.isOver(mouseX, mouseY, x, viewTop, width, view);
        int rowY = viewTop - offset;
        for (ModuleRow row : rows) {
            row.place(x, rowY, width, mouseX, mouseY, inView);
            if (rowY + GuiTheme.ROW_HEIGHT > viewTop && rowY < viewTop + view) {
                row.render(context, mouseX, mouseY);
            }
            rowY += GuiTheme.ROW_HEIGHT;
        }
    }

    private void place(int x, int y, int width, int mouseX, int mouseY, boolean hoverAllowed) {
        this.x = x;
        this.y = y;
        this.width = width;
        this.hoverActive = hoverAllowed;
        this.placed = true;
        fadeHover(hoverAllowed
            && SettingWidget.isOver(mouseX, mouseY, x, y, width, GuiTheme.ROW_HEIGHT));
    }

    private void render(GuiGraphicsExtractor context, int mouseX, int mouseY) {
        Font font = ClientFonts.gui();
        int w = width;
        // The last pixel of the row pitch is the rule between rows.
        int h = GuiTheme.ROW_HEIGHT - 1;

        boolean hovered = hoverActive
            && SettingWidget.isOver(mouseX, mouseY, x, y, w, GuiTheme.ROW_HEIGHT);
        boolean open = card.shows(module);

        boolean on = module.isEnabled();
        context.fill(x, y, x + w, y + h, GuiTheme.rowFill(on, open ? 1 : hoverFade));
        context.fill(x, y + h, x + w, y + GuiTheme.ROW_HEIGHT, GuiTheme.RULE);

        context.guiRenderState.up();
        if (on) {
            context.fill(x, y, x + 2, y + h, GuiTheme.accent());
        }
        boolean starred = Favourites.has(module);
        boolean starShown = starred || hovered;
        int changed = ResetMarks.shownChanges(SettingBlock.of(module));
        // A fixed inset keeps the name still when the accent bar appears. Only a star that stays
        // takes room from the name. The one a pointer brings lies over the end of a long name.
        int nameRight = starred ? starX() : x + w - ARROW_ZONE;
        context.enableScissor(x, y, starShown ? starX() : nameRight, y + h);
        renderName(context, font, module.getName(), x + NAME_INSET, nameRight, GuiTheme.textY(y, h),
            on ? GuiTheme.text() : GuiTheme.textDim(), changed > 0);
        context.disableScissor();
        renderArrow(context, x + w, y, h,
            open ? GuiTheme.accentText() : hovered ? GuiTheme.text() : GuiTheme.scrollThumb());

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

    static void renderArrow(GuiGraphicsExtractor context, int rowRight, int y, int h, int colour) {
        RenderUtil.sideChevron(context, rowRight - ARROW_INSET, y + (h - RenderUtil.CHEVRON_WIDTH) / 2, colour);
    }

    private void fadeHover(boolean hovered) {
        long now = System.currentTimeMillis();
        float delta = lastFrame == 0 ? 0.05f : Math.min(0.1f, (now - lastFrame) / 1000f);
        lastFrame = now;
        float step = delta * 9f;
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
        if (!placed || !SettingWidget.isOver(mx, my, x, y, width, GuiTheme.ROW_HEIGHT)) {
            return false;
        }
        clickModule(module, button, mx >= starX() && mx < starX() + STAR_ZONE, mx >= x + width - ARROW_ZONE,
            () -> card.toggle(SettingBlock.of(module), x, x + width, y));
        return true;
    }
}
