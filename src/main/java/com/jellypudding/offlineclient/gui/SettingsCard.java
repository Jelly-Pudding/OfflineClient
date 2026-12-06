package com.jellypudding.offlineclient.gui;

import com.jellypudding.offlineclient.render.ClientFonts;
import com.jellypudding.offlineclient.util.InputUtil;
import com.jellypudding.offlineclient.util.RenderUtil;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;

import java.util.List;

// The settings of one module or one piece of the overlay in a box of their own beside the list
// they were opened from. A panel is too narrow to show a setting in full.
public final class SettingsCard {

    // Wide enough for the longest name beside its value in the game's own font.
    public static final int WIDTH = 208;

    private static final int GAP = 5;
    private static final int MARGIN = 6;
    private static final int CLOSE_ZONE = 14;
    private static final int PILL_GAP = 2;
    private static final int ABOUT_PAD = 4;

    private final SettingWidget.Host host;
    private final SettingWidget.Drag drag = new SettingWidget.Drag();
    private final ScrollBar scrollBar = new ScrollBar();

    // Null whilst the card is shut.
    private SettingBlock block;
    private List<String> about = List.of();
    private Font wrappedWith;

    private int x;
    private int y;
    private int viewWidth;
    private int viewHeight;
    private int ceiling;

    // The edges of the list and the top of the row the card was opened from.
    private record Anchor(int left, int right, int top) {
    }

    // Null once the card has been put beside it. That waits for the size of the screen.
    private Anchor anchor;
    private boolean moving;
    private int grabX;
    private int grabY;

    public SettingsCard(SettingWidget.Host host) {
        this.host = host;
    }

    public boolean isOpen() {
        return block != null;
    }

    public boolean shows(Object owner) {
        return block != null && block.owner() == owner;
    }

    // A second ask for the card that is open shuts it.
    public void toggle(SettingBlock asked, int left, int right, int top) {
        if (shows(asked.owner())) {
            close();
            return;
        }
        close();
        block = asked;
        anchor = new Anchor(left, right, top);
        wrappedWith = null;
        scrollBar.setOffset(0);
    }

    public void close() {
        drag.cancel();
        scrollBar.release();
        moving = false;
        block = null;
    }

    public boolean isOver(double mx, double my) {
        return block != null && mx >= x && mx < x + WIDTH && my >= y && my < y + height();
    }

    private int aboutHeight() {
        return about.isEmpty() ? 0 : about.size() * lineHeight() + 2 * ABOUT_PAD;
    }

    private int lineHeight() {
        return wrappedWith == null ? 0 : wrappedWith.lineHeight + 1;
    }

    private int contentHeight() {
        return SettingWidget.blockHeight(block, host);
    }

    private int contentTop() {
        return y + GuiTheme.HEADER_HEIGHT + aboutHeight();
    }

    // Everything but the rows.
    private int chrome() {
        return GuiTheme.HEADER_HEIGHT + aboutHeight() + PanelFrame.RIM;
    }

    private int view() {
        int room = viewHeight - MARGIN - y - chrome();
        return Math.clamp(room, Math.min(GuiTheme.SETTING_HEIGHT, contentHeight()), contentHeight());
    }

    private int height() {
        return chrome() + view();
    }

    // The side of the list with the more room. The card starts level with its row and moves up
    // as far as it has to for its whole height to show.
    private void place() {
        int right = anchor.right() + GAP;
        boolean fits = right + WIDTH <= viewWidth - MARGIN;
        x = Math.clamp(fits ? right : anchor.left() - GAP - WIDTH, MARGIN,
            Math.max(MARGIN, viewWidth - MARGIN - WIDTH));
        int top = ceiling + MARGIN;
        y = Math.clamp(anchor.top(), top, Math.max(top, viewHeight - MARGIN - chrome() - contentHeight()));
        anchor = null;
    }

    // Whatever is above the ceiling keeps that band to itself.
    public void update(int mouseX, int mouseY, int viewWidth, int viewHeight, int ceiling) {
        if (block == null) {
            return;
        }
        this.viewWidth = viewWidth;
        this.viewHeight = viewHeight;
        this.ceiling = ceiling;
        Font font = ClientFonts.gui();
        if (font != wrappedWith) {
            wrappedWith = font;
            about = RenderUtil.wrap(font, block.about(), WIDTH - 2 * GuiTheme.PAD);
        }
        if (anchor != null) {
            place();
        }
        if (moving) {
            x = PanelFrame.draggedX(mouseX - grabX, WIDTH, viewWidth);
            y = PanelFrame.draggedY(mouseY - grabY, ceiling, viewHeight);
        }
        int full = contentHeight();
        int view = view();
        scrollBar.setOffset(ScrollBar.clamp(scrollBar.getOffset(), full, view));
        scrollBar.update(mouseY, full, view);
    }

    public void render(GuiGraphicsExtractor context, int mouseX, int mouseY) {
        if (block == null) {
            return;
        }
        Font font = wrappedWith;
        int full = contentHeight();
        int view = view();
        // The card lies over panels and gaps alike. A see through one would show both.
        RenderUtil.roundedBorderedRect(context, x - 1, y - 1, x + WIDTH + 1, y + height() + 1, GuiTheme.CORNER + 1,
            GuiTheme.bgSolid(), GuiTheme.accent());
        context.guiRenderState.up();
        renderHeader(context, font, mouseX, mouseY);
        int top = contentTop();
        RenderUtil.roundedRect(context, x, y + GuiTheme.HEADER_HEIGHT, x + WIDTH, top + view + PanelFrame.RIM,
            GuiTheme.CORNER, GuiTheme.bgPanel(), false, true);
        context.guiRenderState.up();
        for (int i = 0; i < about.size(); i++) {
            context.text(font, about.get(i), x + GuiTheme.PAD,
                y + GuiTheme.HEADER_HEIGHT + ABOUT_PAD + i * lineHeight(), GuiTheme.textDim(), false);
        }

        int rowW = ScrollBar.rowWidth(WIDTH, full, view);
        boolean inView = SettingWidget.isOver(mouseX, mouseY, x, top, rowW, view);
        drag.follow(SettingWidget.blockContentX(x), SettingWidget.blockContentWidth(rowW), mouseX, mouseY);
        context.enableScissor(x, top, x + rowW, top + view);
        SettingWidget.renderBlock(context, block, x, top - scrollBar.getOffset(), rowW, mouseX, mouseY, inView,
            host);
        context.disableScissor();
        scrollBar.render(context, x, WIDTH, top, view, full, mouseX, mouseY);
    }

    private void renderHeader(GuiGraphicsExtractor context, Font font, int mouseX, int mouseY) {
        PanelFrame.renderBand(context, font, block.name(), x, y, WIDTH, x + WIDTH - marksLeft(), false);
        if (block.switches()) {
            GuiTheme.switchPill(context, pillX(), PanelFrame.bandMiddle(y, GuiTheme.SWITCH_HEIGHT),
                GuiTheme.SWITCH_WIDTH, GuiTheme.SWITCH_HEIGHT, block.isOn());
        }
        context.text(font, GuiTheme.CROSS, x + WIDTH - CLOSE_ZONE + (CLOSE_ZONE - font.width(GuiTheme.CROSS)) / 2,
            PanelFrame.bandMiddle(y, GuiTheme.TEXT_HEIGHT),
            overClose(mouseX, mouseY) ? GuiTheme.text() : GuiTheme.textDim(), false);
    }

    private int pillX() {
        return x + WIDTH - CLOSE_ZONE - GuiTheme.SWITCH_WIDTH - PILL_GAP;
    }

    // Where the title has to end.
    private int marksLeft() {
        return block.switches() ? pillX() - PILL_GAP : x + WIDTH - CLOSE_ZONE;
    }

    private boolean overClose(double mx, double my) {
        return mx >= x + WIDTH - CLOSE_ZONE && mx < x + WIDTH && my >= y && my < y + GuiTheme.HEADER_HEIGHT;
    }

    private boolean overPill(double mx, double my) {
        return block.switches() && mx >= pillX() - PILL_GAP && mx < pillX() + GuiTheme.SWITCH_WIDTH + PILL_GAP
            && my >= y && my < y + GuiTheme.HEADER_HEIGHT;
    }

    // True for any press on the card. Nothing under it gets the click.
    public boolean mouseClicked(double mx, double my, int button) {
        if (!isOver(mx, my)) {
            return false;
        }
        int top = contentTop();
        if (my < y + GuiTheme.HEADER_HEIGHT) {
            clickHeader(mx, my, button);
        } else if (my >= top) {
            int full = contentHeight();
            int view = view();
            if (!scrollBar.press(mx, my, x, WIDTH, top, view, full) && my < top + view) {
                SettingWidget.clickBlock(block, mx, my, x, top - scrollBar.getOffset(),
                    ScrollBar.rowWidth(WIDTH, full, view), button, host, drag);
            }
        }
        return true;
    }

    private void clickHeader(double mx, double my, int button) {
        if (!InputUtil.isLeft(button)) {
            return;
        }
        if (overClose(mx, my)) {
            close();
        } else if (overPill(mx, my)) {
            block.flip();
        } else {
            moving = true;
            grabX = (int) mx - x;
            grabY = (int) my - y;
        }
    }

    public void mouseReleased() {
        moving = false;
        scrollBar.release();
        drag.release();
    }

    public boolean wheel(double mx, double my, double amount) {
        if (!isOver(mx, my)) {
            return false;
        }
        int full = contentHeight();
        int view = view();
        scrollBar.scroll(ScrollBar.wheelDelta(amount, full, view), full, view);
        return true;
    }
}
