package com.jellypudding.offlineclient.gui;

import com.google.gson.JsonObject;
import com.jellypudding.offlineclient.render.ClientFonts;
import com.jellypudding.offlineclient.util.InputUtil;
import com.jellypudding.offlineclient.util.RenderUtil;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;

public abstract class PanelFrame {

    private static final int MIN_VIEW = 16;
    private static final int MIN_WIDTH = 60;
    private static final int MAX_WIDTH = 320;

    // The strip of backing under the last row.
    static final int RIM = 2;
    private static final int RULE = 2;

    private static final int MARKER_ZONE = 14;
    private static final int MARKER_INSET = 11;
    private static final double MARKER_REACH = 1.5;

    private final String title;
    private final int startWidth;
    private final int startHeight;
    private final ScrollBar scrollBar = new ScrollBar();

    private int x;
    private int y;
    private int width;
    private boolean collapsed;

    // Whatever is above owns that band.
    private int topLimit;
    private boolean placed;
    private boolean dragging;
    private int dragOffsetX;
    private int dragOffsetY;

    private boolean sizeLeft;
    private boolean sizeRight;
    private boolean sizeTop;
    private boolean sizeBottom;

    // Nought fills the room down to the floor.
    private int viewHeight;
    private int screenHeight;
    private int floor;

    // A start height of nought makes a box that fills the room it is given.
    protected PanelFrame(String title, int x, int y, int width, int startHeight) {
        this.title = title;
        this.x = x;
        this.y = y;
        this.startWidth = width;
        this.width = width;
        this.startHeight = startHeight;
        this.viewHeight = startHeight;
    }

    protected abstract int contentHeight();

    protected abstract void renderContent(GuiGraphicsExtractor context, int viewTop, int view,
                                          int mouseX, int mouseY);

    protected abstract boolean clickContent(double mx, double my, int button, int viewTop, int view);

    protected abstract void releaseContent();

    // What lies open in the box beyond its rows. A box with a height of its own grows by it.
    protected int openHeight() {
        return 0;
    }

    protected int footerHeight() {
        return 0;
    }

    protected void renderFooter(GuiGraphicsExtractor context, int top) {
    }

    public String getTitle() {
        return title;
    }

    public int getX() {
        return x;
    }

    public int getY() {
        return y;
    }

    public int getWidth() {
        return width;
    }

    public boolean isCollapsed() {
        return collapsed;
    }

    public int getScrollOffset() {
        return scrollBar.getOffset();
    }

    // Until the user has put the box somewhere a resize of the window lays it out again.
    public boolean isPlaced() {
        return placed;
    }

    public void setPosition(int x, int y) {
        this.x = x;
        this.y = y;
    }

    public void setWidth(int width) {
        this.width = Math.clamp(width, MIN_WIDTH, MAX_WIDTH);
    }

    public void setCollapsed(boolean collapsed) {
        this.collapsed = collapsed;
    }

    // Nought or less means the box was never sized and gets the start height.
    private void setViewHeight(int viewHeight) {
        this.viewHeight = viewHeight > 0 ? viewHeight : startHeight;
    }

    // Where a box that fills its room ends. The layout says for a box nobody has placed.
    public void setFloor(int floor) {
        this.floor = floor;
    }

    private void setScrollOffset(int offset) {
        scrollBar.setOffset(offset);
    }

    private void setPlaced(boolean placed) {
        this.placed = placed;
    }

    public void writeFrame(JsonObject state) {
        state.addProperty("x", x);
        state.addProperty("y", y);
        state.addProperty("width", width);
        state.addProperty("height", viewHeight);
        state.addProperty("collapsed", collapsed);
        state.addProperty("scroll", scrollBar.getOffset());
        state.addProperty("placed", placed);
    }

    public void readFrame(JsonObject state) {
        if (state.has("x") && state.has("y")) {
            setPosition(state.get("x").getAsInt(), state.get("y").getAsInt());
        }
        if (state.has("width")) {
            setWidth(state.get("width").getAsInt());
        }
        if (state.has("height")) {
            setViewHeight(state.get("height").getAsInt());
        }
        if (state.has("collapsed")) {
            setCollapsed(state.get("collapsed").getAsBoolean());
        }
        if (state.has("scroll")) {
            setScrollOffset(state.get("scroll").getAsInt());
        }
        if (state.has("placed")) {
            setPlaced(state.get("placed").getAsBoolean());
        }
    }

    // A box that fills its room ends on a whole row.
    protected final int viewportHeight() {
        int full = contentHeight();
        int chrome = GuiTheme.HEADER_HEIGHT + footerHeight() + RIM;
        int limit = viewHeight > 0 ? viewHeight + openHeight() : full;
        if (viewHeight <= 0 && floor > 0) {
            limit = floor - y - chrome;
            limit -= limit % GuiTheme.rowHeight();
        }
        if (screenHeight > 0) {
            limit = Math.min(limit, screenHeight - y - chrome);
        }
        return Math.clamp(limit, minView(), full);
    }

    // A box that filled its room keeps the height it has once the player takes hold of it.
    private void place() {
        if (viewHeight <= 0) {
            viewHeight = viewportHeight();
        }
        placed = true;
    }

    private int minView() {
        return Math.min(MIN_VIEW, contentHeight());
    }

    private int getTotalHeight() {
        if (collapsed) {
            return GuiTheme.HEADER_HEIGHT;
        }
        return GuiTheme.HEADER_HEIGHT + viewportHeight() + RIM + footerHeight();
    }

    public final boolean isOver(double mx, double my) {
        return mx >= x - GuiTheme.GRAB && mx < x + width + GuiTheme.GRAB
            && my >= y - GuiTheme.GRAB && my < y + getTotalHeight() + GuiTheme.GRAB;
    }

    private boolean contains(double mx, double my) {
        return mx >= x && mx < x + width && my >= y && my < y + getTotalHeight();
    }

    public final int[] bounds() {
        return new int[] {x - 1, y - 1, x + width + 1, y + getTotalHeight() + 1};
    }

    public final void wheel(double scrollY) {
        int full = contentHeight();
        int view = viewportHeight();
        scrollBar.scroll(ScrollBar.wheelDelta(scrollY, full, view), full, view);
    }

    private boolean nearLeft(double mx, double my) {
        return mx >= x - GuiTheme.GRAB && mx <= x + 1
            && my >= y - GuiTheme.GRAB && my < y + getTotalHeight() + GuiTheme.GRAB;
    }

    private boolean nearRight(double mx, double my) {
        return mx >= x + width - 1 && mx <= x + width + GuiTheme.GRAB
            && my >= y - GuiTheme.GRAB && my < y + getTotalHeight() + GuiTheme.GRAB;
    }

    private boolean nearTop(double mx, double my) {
        return !collapsed && my >= y - GuiTheme.GRAB && my <= y + 1
            && mx >= x - GuiTheme.GRAB && mx < x + width + GuiTheme.GRAB;
    }

    private boolean nearBottom(double mx, double my) {
        int bottom = y + getTotalHeight();
        return !collapsed && my >= bottom - 1 && my <= bottom + GuiTheme.GRAB
            && mx >= x - GuiTheme.GRAB && mx < x + width + GuiTheme.GRAB;
    }

    // Moving and resizing happen before anything draws. A box that covers
    // this one needs to know where it ended up.
    public final void update(int mouseX, int mouseY, int viewW, int viewH, int ceiling) {
        screenHeight = viewH;
        topLimit = ceiling;

        if (dragging) {
            x = draggedX(mouseX - dragOffsetX, width, viewW);
            y = draggedY(mouseY - dragOffsetY, ceiling, viewH);
        }
        applyResize(mouseX, mouseY);
        int full = contentHeight();
        int view = viewportHeight();
        scrollBar.setOffset(ScrollBar.clamp(scrollBar.getOffset(), full, view));
        scrollBar.update(mouseY, full, view);
    }

    public final void render(GuiGraphicsExtractor context, int mouseX, int mouseY) {
        int total = getTotalHeight();
        RenderUtil.roundedOutline(context, x - 1, y - 1, x + width + 1, y + total + 1,
            GuiTheme.corner() + 1, GuiTheme.outline());
        context.guiRenderState.up();
        renderGrabBands(context, mouseX, mouseY, total);
        renderHeader(context, mouseX, mouseY);

        if (collapsed) {
            return;
        }
        renderViewport(context, mouseX, mouseY);
    }

    private void renderGrabBands(GuiGraphicsExtractor context, int mouseX, int mouseY, int total) {
        int corner = GuiTheme.corner();
        int hot = GuiTheme.accent();
        if (sizeLeft || nearLeft(mouseX, mouseY)) {
            context.fill(x - 1, y - 1 + corner, x, y + total + 1 - corner, hot);
        }
        if (sizeRight || nearRight(mouseX, mouseY)) {
            context.fill(x + width, y - 1 + corner, x + width + 1, y + total + 1 - corner, hot);
        }
        if (sizeTop || nearTop(mouseX, mouseY)) {
            context.fill(x - 1 + corner, y - 1, x + width + 1 - corner, y, hot);
        }
        if (sizeBottom || nearBottom(mouseX, mouseY)) {
            context.fill(x - 1 + corner, y + total, x + width + 1 - corner, y + total + 1, hot);
        }
        context.guiRenderState.up();
    }

    private void renderHeader(GuiGraphicsExtractor context, int mouseX, int mouseY) {
        renderBand(context, ClientFonts.gui(), title, x, y, width, MARKER_ZONE, collapsed);
        RenderUtil.chevron(context, markerX(), markerY(), collapsed,
            overMarker(mouseX, mouseY) ? GuiTheme.text() : GuiTheme.textDim());
    }

    // The band a box opens with and the rule under it. The title is cut where the marks at the far
    // end begin. A shut box rounds its lower corners too.
    static void renderBand(GuiGraphicsExtractor context, Font font, String title, int x, int y, int width,
                           int marks, boolean shut) {
        int h = GuiTheme.HEADER_HEIGHT;
        RenderUtil.roundedRect(context, x, y, x + width, y + h, GuiTheme.corner(), GuiTheme.bgHeader(), true, shut);
        context.guiRenderState.up();
        int ruleTop = y + h - (shut ? 2 * RULE : RULE);
        int inset = shut ? 1 : 0;
        context.fill(x + inset, ruleTop, x + width - inset, ruleTop + RULE, GuiTheme.accent());

        context.enableScissor(x, y, x + width - marks, y + h);
        RenderUtil.gradientText(context, font, title, x + GuiTheme.PAD, bandMiddle(y, GuiTheme.TEXT_HEIGHT),
            GuiTheme.accentText(), GuiTheme.accent(12));
        context.disableScissor();
    }

    // Where a thing this tall sits in the band above its rule.
    static int bandMiddle(int y, int height) {
        return y + (GuiTheme.HEADER_HEIGHT - RULE - height) / 2;
    }

    // A box held by its band stays on the screen and under whatever owns the top of it.
    static int draggedX(int wanted, int width, int viewW) {
        return Math.clamp(wanted, 0, Math.max(0, viewW - width));
    }

    static int draggedY(int wanted, int ceiling, int viewH) {
        return Math.clamp(wanted, ceiling, Math.max(ceiling, viewH - GuiTheme.HEADER_HEIGHT));
    }

    private int markerX() {
        return x + width - MARKER_INSET;
    }

    private int markerY() {
        return bandMiddle(y, RenderUtil.CHEVRON_HEIGHT);
    }

    private boolean overMarker(int mx, int my) {
        return RenderUtil.overChevron(mx, my, markerX(), markerY(), collapsed, MARKER_REACH);
    }

    private void renderViewport(GuiGraphicsExtractor context, int mouseX, int mouseY) {
        int viewTop = y + GuiTheme.HEADER_HEIGHT;
        int view = viewportHeight();

        RenderUtil.roundedRect(context, x, viewTop, x + width, viewTop + view + RIM + footerHeight(),
            GuiTheme.corner(), GuiTheme.bgPanel(), false, true);
        context.guiRenderState.up();
        if (view <= 0) {
            return;
        }

        // A row is as wide as its box. The bar lies over the blank end of it.
        context.enableScissor(x, viewTop, x + width, viewTop + view);
        renderContent(context, viewTop, view, mouseX, mouseY);
        context.disableScissor();
        context.guiRenderState.up();
        scrollBar.render(context, x, width, viewTop, view, contentHeight(), mouseX, mouseY);
        if (footerHeight() > 0) {
            renderFooter(context, viewTop + view + RIM);
        }
    }

    private void applyResize(int mouseX, int mouseY) {
        if (sizeRight) {
            setWidth(mouseX - x);
        }
        if (sizeLeft) {
            int right = x + width;
            int newX = Math.clamp(mouseX, right - MAX_WIDTH, right - MIN_WIDTH);
            x = newX;
            width = right - newX;
        }
        int full = contentHeight();
        int open = openHeight();
        if (sizeBottom) {
            viewHeight = Math.clamp(mouseY - y - GuiTheme.HEADER_HEIGHT - footerHeight() - RIM - open,
                minView(), Math.max(minView(), full - open));
        }
        if (sizeTop) {
            int base = y + viewportHeight();
            int maxY = base - minView() - open;
            int minY = Math.clamp(base - full, topLimit, Math.max(topLimit, maxY));
            int newY = Math.clamp(mouseY, minY, Math.max(minY, maxY));
            viewHeight = base - newY - open;
            y = newY;
        }
    }

    public final boolean mouseClicked(double rawMx, double rawMy, int button) {
        int mx = (int) rawMx;
        int my = (int) rawMy;

        if (clickEdges(mx, my, button)) {
            return true;
        }
        if (my >= y && my < y + GuiTheme.HEADER_HEIGHT && mx >= x && mx < x + width) {
            clickHeader(mx, my, button);
            return true;
        }
        if (collapsed) {
            return false;
        }

        int viewTop = y + GuiTheme.HEADER_HEIGHT;
        int view = viewportHeight();
        if (mx < x || mx >= x + width || my < viewTop || my >= viewTop + view) {
            return contains(mx, my);
        }

        if (!scrollBar.press(mx, my, x, width, viewTop, view, contentHeight())) {
            clickContent(mx, my, button, viewTop, view);
        }
        return true;
    }

    private boolean clickEdges(int mx, int my, int button) {
        boolean l = nearLeft(mx, my);
        boolean r = nearRight(mx, my);
        boolean t = nearTop(mx, my);
        boolean b = nearBottom(mx, my);
        if (!l && !r && !t && !b) {
            return false;
        }
        if (InputUtil.isLeft(button)) {
            sizeLeft = l;
            sizeRight = r;
            sizeTop = t;
            sizeBottom = b;
            place();
        } else if (InputUtil.isRight(button)) {
            place();
            if (l || r) {
                width = startWidth;
            }
            if (t || b) {
                viewHeight = startHeight;
                scrollBar.setOffset(0);
            }
        }
        return true;
    }

    private void clickHeader(int mx, int my, int button) {
        if (InputUtil.isRight(button) || (InputUtil.isLeft(button) && overMarker(mx, my))) {
            collapsed = !collapsed;
        } else if (InputUtil.isLeft(button)) {
            dragging = true;
            place();
            dragOffsetX = mx - x;
            dragOffsetY = my - y;
        }
    }

    public final void mouseReleased() {
        dragging = false;
        scrollBar.release();
        sizeLeft = false;
        sizeRight = false;
        sizeTop = false;
        sizeBottom = false;
        releaseContent();
    }

    // A press still held is dropped and not finished because the screen is going away.
    public final void releaseDrags() {
        cancelContent();
    }

    protected void cancelContent() {
        releaseContent();
    }
}
