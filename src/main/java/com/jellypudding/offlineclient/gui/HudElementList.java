package com.jellypudding.offlineclient.gui;

import com.google.gson.JsonObject;
import com.jellypudding.offlineclient.OfflineClient;
import com.jellypudding.offlineclient.hud.GamePartElement;
import com.jellypudding.offlineclient.hud.HudElement;
import com.jellypudding.offlineclient.render.ClientFonts;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;

import java.util.List;

public final class HudElementList extends PanelFrame {

    // Wide enough for the longest name of a piece and the mark of a change in the game's own font.
    private static final int WIDTH = 132;
    private static final int PAD = 5;
    private static final int TOP = 6;
    private static final int START_HEIGHT = 190;

    private static final String GAME_HEADING = "The game's HUD";
    private static final int HEADING_HEIGHT = GuiTheme.SETTING_HEIGHT;

    private final List<HudElement> elements;
    private final HudElement firstGamePart;
    private final HudFoot foot;
    private final String stateKey;
    private final SettingWidget.Host host;
    private final SettingsCard card;

    private HudElement hovered;

    HudElementList(String title, int x, String stateKey, List<HudElement> elements, SettingWidget.Host host,
                   SettingsCard card, HudFoot foot) {
        super(title, x, TOP, WIDTH, START_HEIGHT);
        this.elements = elements;
        this.stateKey = stateKey;
        this.host = host;
        this.card = card;
        this.foot = foot;
        firstGamePart = elements.stream().filter(GamePartElement.class::isInstance).findFirst().orElse(null);
        SavedLayout.read(title, this::restore);
    }

    private boolean restore() {
        JsonObject gui = OfflineClient.INSTANCE.getConfigManager().getGuiState();
        if (!gui.has(stateKey) || !gui.get(stateKey).isJsonObject()) {
            return false;
        }
        readFrame(gui.getAsJsonObject(stateKey));
        return true;
    }

    public void save() {
        JsonObject state = new JsonObject();
        writeFrame(state);
        OfflineClient.INSTANCE.getConfigManager().getGuiState().add(stateKey, state);
    }

    public HudElement getHovered() {
        return hovered;
    }

    private int headingAbove(HudElement element) {
        return element == firstGamePart ? HEADING_HEIGHT : 0;
    }

    @Override
    protected int contentHeight() {
        int height = 0;
        for (HudElement element : elements) {
            height += headingAbove(element) + GuiTheme.ROW_HEIGHT;
        }
        return height;
    }

    @Override
    protected int footerHeight() {
        return foot.height(ClientFonts.gui(), getWidth());
    }

    @Override
    protected void renderFooter(GuiGraphicsExtractor context, int top) {
        foot.render(context, ClientFonts.gui(), getX(), top, getWidth());
    }

    @Override
    protected void renderContent(GuiGraphicsExtractor context, int viewTop, int view, int mouseX, int mouseY) {
        Font font = ClientFonts.gui();
        hovered = null;
        boolean inView = SettingWidget.isOver(mouseX, mouseY, getX(), viewTop, getWidth(), view);
        int y = viewTop - getScrollOffset();
        for (HudElement element : elements) {
            if (element == firstGamePart) {
                context.text(font, SettingWidget.trimEnd(font, GAME_HEADING, getWidth() - PAD * 2), getX() + PAD,
                    GuiTheme.textY(y, HEADING_HEIGHT), GuiTheme.textDim(), false);
            }
            y += headingAbove(element);
            if (y + GuiTheme.ROW_HEIGHT > viewTop && y < viewTop + view) {
                renderRow(context, font, element, y, mouseX, mouseY, inView);
            }
            y += GuiTheme.ROW_HEIGHT;
        }
    }

    private void renderRow(GuiGraphicsExtractor context, Font font, HudElement element, int y,
                           int mouseX, int mouseY, boolean inView) {
        int h = GuiTheme.ROW_HEIGHT - 1;
        int right = getX() + getWidth();
        boolean over = inView
            && SettingWidget.isOver(mouseX, mouseY, getX(), y, getWidth(), GuiTheme.ROW_HEIGHT);
        boolean on = element.isActive();
        boolean open = card.shows(element);
        context.fill(getX(), y, right, y + h, GuiTheme.rowFill(on, over || open ? 1 : 0));
        context.fill(getX(), y + h, right, y + GuiTheme.ROW_HEIGHT, GuiTheme.RULE);
        context.guiRenderState.up();
        SettingBlock block = SettingBlock.of(element);
        int changed = ResetMarks.shownChanges(block);
        if (over) {
            hovered = element;
            host.setTooltip(ResetMarks.withCount(element.getDescription(), changed));
        }

        int pillX = right - ModuleRow.ARROW_ZONE - GuiTheme.SWITCH_WIDTH;
        ModuleRow.renderName(context, font, element.getName(), getX() + PAD, pillX - PAD, GuiTheme.textY(y, h),
            on ? GuiTheme.text() : GuiTheme.textFaint(), changed > 0);
        GuiTheme.switchPill(context, pillX, y + (h - GuiTheme.SWITCH_HEIGHT) / 2, GuiTheme.SWITCH_WIDTH,
            GuiTheme.SWITCH_HEIGHT, on);
        ModuleRow.renderArrow(context, right, y, h,
            open ? GuiTheme.accentText() : over ? GuiTheme.text() : GuiTheme.textFaint());
    }

    @Override
    protected boolean clickContent(double mx, double my, int button, int viewTop, int view) {
        int y = viewTop - getScrollOffset();
        for (HudElement element : elements) {
            y += headingAbove(element);
            if (SettingWidget.isOver(mx, my, getX(), y, getWidth(), GuiTheme.ROW_HEIGHT)) {
                SettingBlock block = SettingBlock.of(element);
                int top = y;
                ModuleRow.clickRow(button, mx >= getX() + getWidth() - ModuleRow.ARROW_ZONE, block::flip,
                    () -> card.toggle(block, getX(), getX() + getWidth(), top));
                return true;
            }
            y += GuiTheme.ROW_HEIGHT;
        }
        return false;
    }
}
