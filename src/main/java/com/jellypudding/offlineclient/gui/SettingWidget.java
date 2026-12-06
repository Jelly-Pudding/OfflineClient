package com.jellypudding.offlineclient.gui;

import com.jellypudding.offlineclient.OfflineClient;
import com.jellypudding.offlineclient.render.ClientFonts;
import com.jellypudding.offlineclient.setting.ActionSetting;
import com.jellypudding.offlineclient.setting.BoolSetting;
import com.jellypudding.offlineclient.setting.ColorSetting;
import com.jellypudding.offlineclient.setting.EnumSetting;
import com.jellypudding.offlineclient.setting.GridSetting;
import com.jellypudding.offlineclient.setting.KeybindSetting;
import com.jellypudding.offlineclient.setting.NumberSetting;
import com.jellypudding.offlineclient.setting.PickList;
import com.jellypudding.offlineclient.setting.RankSetting;
import com.jellypudding.offlineclient.setting.Setting;
import com.jellypudding.offlineclient.setting.TextSetting;
import com.jellypudding.offlineclient.util.ColorUtil;
import com.jellypudding.offlineclient.util.InputUtil;
import com.jellypudding.offlineclient.util.KeyUse;
import com.jellypudding.offlineclient.util.RenderUtil;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

public final class SettingWidget {

    private static final int PAD = GuiTheme.PAD;

    private static final int VALUE_BAND = GuiTheme.SETTING_HEIGHT - 5;
    // A thin track keeps clear of the tails of the letters above it.
    private static final int TRACK = 2;
    // The least space between a name and the value at the other end of its row.
    private static final int VALUE_GAP = 6;
    static final int INDENT = 10;
    private static final int BOX = 9;

    private static final int SUB_INDENT = 8;

    private static final int FOLD_ZONE = 8;

    private static final int COLOR_BARS = 3;
    private static final int BAR_HEIGHT = 4;
    private static final int BAR_PITCH = 7;
    private static final int OPEN_MARGIN = 3;
    private static final int HEX_HEIGHT = 12;
    private static final String HEX_LABEL = "Hex";
    private static final int OPTION_HEIGHT = 12;
    private static final int OPTION_DOT = 3;
    private static final int OPTION_INSET = 2;
    private static final int OPTION_GAP = 5;
    // No code is wider than six of the widest digit.
    private static final String WIDEST_HEX = ColorSetting.HEX_MARK + "DDDDDD";
    private static final int HUE_CHANNEL = 0;
    private static final int SATURATION_CHANNEL = 1;
    private static final int BRIGHTNESS_CHANNEL = 2;

    private static final int ENTRY_HEIGHT = 18;
    private static final int ICON = 16;
    private static final int GRIP_WIDTH = 3;
    private static final int GRIP_HEIGHT = 5;
    private static final int DRAG_SLOP = 3;
    private static final int OFF_VEIL = 0xB0;

    private static final int GRID_SPAN = 72;
    private static final int MAX_CELL_PITCH = 12;
    private static final int CELL_GAP = 1;
    private static final int GRID_MARGIN = 3;
    private static final int MIDDLE_DOT = 2;

    private static final String PRESS_MARK = "»";
    private static final int TICK_ROOM = 9;

    private static final String SWITCH_LABEL = "toggle";
    private static final String HOLD_LABEL = "hold";
    private static final String SWITCH_HELP =
        "The key switches the module on and off. Click to keep the module on only whilst the key is down.";
    private static final String HOLD_HELP =
        "The module is on only whilst the key is down. Click to make the key switch it on and off.";
    private static final int CHIP_GAP = 3;
    private static final String RANK_HELP =
        "Drag a row up or down to change the order. Click it to switch it on or off.";
    private static final String GRID_HELP =
        "Click or drag to paint cells. Right click rubs them out.";
    private static final String HEX_HELP =
        "Click to type the colour as a hex code such as " + ColorSetting.HEX_MARK + "33CCFF. The code can be"
            + " copied there and pasted into another colour.";
    private static final String ELLIPSIS = "…";

    private SettingWidget() {
    }

    public interface Host {

        void setTooltip(String text);

        boolean isEditing(Setting<?> setting);

        TextField getEditField();

        boolean isBinding(KeybindSetting setting);

        void startEditing(NumberSetting setting);

        void startEditing(TextSetting setting);

        void startEditing(ColorSetting setting);

        void startListening(KeybindSetting setting);

        void openPicker(PickList<?> setting);

        // One row at a time lies open and shows more than its line.
        boolean isOpen(Setting<?> setting);

        void toggleOpen(Setting<?> setting);
    }

    // A slider or colour bar keeps following the mouse even when it leaves the row.
    public static final class Drag {

        private NumberSetting slider;
        private ColorSetting color;
        private int channel;

        private RankSetting<?> rank;
        private int rankIndex;
        private double pressY;
        private double firstTop;
        // A press that never travels is a click.
        private boolean travelled;

        private GridSetting grid;
        private GridBox gridBox;
        private boolean paint;
        // Null whilst the pointer is off the grid.
        private GridSetting.Cell lastCell;

        private int indent;

        private boolean isActive() {
            return slider != null || color != null || rank != null || grid != null;
        }

        private void grab(RankSetting<?> setting, int index, double mouseY, int top) {
            rank = setting;
            rankIndex = index;
            pressY = mouseY;
            firstTop = top;
            travelled = false;
        }

        private void paint(GridSetting setting, GridBox box, GridSetting.Cell cell, boolean on) {
            grid = setting;
            gridBox = box;
            paint = on;
            lastCell = cell;
        }

        public void follow(int x, int width, int mouseX, int mouseY) {
            if (slider != null) {
                slider.setFromSlider(fraction(x + indent, width - indent, mouseX));
            }
            if (color != null) {
                setChannel(color, channel, (float) fraction(x + indent, width - indent, mouseX));
            }
            if (rank != null) {
                followRank(mouseY);
            }
            if (grid != null) {
                followGrid(mouseX, mouseY);
            }
        }

        // Paints the cells between the last frame and this one. A quick stroke leaves no gaps.
        private void followGrid(int mouseX, int mouseY) {
            GridSetting.Cell cell = gridBox.cellAt(mouseX, mouseY);
            if (cell == null || cell.equals(lastCell)) {
                lastCell = cell;
                return;
            }
            GridSetting.Cell from = lastCell == null ? cell : lastCell;
            int steps = Math.max(1,
                Math.max(Math.abs(cell.column() - from.column()), Math.abs(cell.row() - from.row())));
            for (int step = 1; step <= steps; step++) {
                float share = (float) step / steps;
                grid.set(Math.round(from.column() + (cell.column() - from.column()) * share),
                    Math.round(from.row() + (cell.row() - from.row()) * share), paint);
            }
            lastCell = cell;
        }

        private void followRank(int mouseY) {
            travelled |= Math.abs(mouseY - pressY) > DRAG_SLOP;
            if (!travelled) {
                return;
            }
            int target = Math.clamp((int) Math.floor((mouseY - firstTop) / ENTRY_HEIGHT), 0, rank.size() - 1);
            if (target != rankIndex) {
                rank.move(rankIndex, target);
                rankIndex = target;
            }
        }

        // A screen closing mid press does this.
        public void cancel() {
            rank = null;
            release();
        }

        public void release() {
            if (rank != null && !travelled) {
                rank.toggle(rankIndex);
            }
            if (isActive()) {
                OfflineClient.INSTANCE.getConfigManager().saveSoon();
            }
            if (slider != null) {
                slider.endSlider();
            }
            slider = null;
            color = null;
            rank = null;
            grid = null;
            gridBox = null;
            lastCell = null;
        }
    }

    private static int rowHeight(Setting<?> setting, Host host) {
        return switch (setting) {
            case ColorSetting color when host.isOpen(color) ->
                GuiTheme.SETTING_HEIGHT + COLOR_BARS * BAR_PITCH + HEX_HEIGHT + OPEN_MARGIN;
            case EnumSetting<?> choice when host.isOpen(choice) ->
                GuiTheme.SETTING_HEIGHT + choice.count() * OPTION_HEIGHT + OPEN_MARGIN;
            case RankSetting<?> rank -> GuiTheme.SETTING_HEIGHT + rank.size() * ENTRY_HEIGHT;
            case GridSetting grid -> GuiTheme.SETTING_HEIGHT + grid.size() * cellPitch(grid.size()) + GRID_MARGIN;
            default -> GuiTheme.SETTING_HEIGHT;
        };
    }

    private static boolean litInParts(Setting<?> setting) {
        return setting instanceof RankSetting || setting instanceof GridSetting
            || setting instanceof ColorSetting || setting instanceof EnumSetting;
    }

    private static int cellPitch(int size) {
        return Math.min(MAX_CELL_PITCH, GRID_SPAN / size);
    }

    private record GridBox(int left, int top, int pitch, int size) {

        private static GridBox of(GridSetting grid, int x, int y, int w) {
            int size = grid.size();
            int full = cellPitch(size);
            int pitch = Math.max(1, Math.min(full, (w - 2 * PAD) / size));
            int span = pitch * size;
            return new GridBox(x + (w - span) / 2, y + GuiTheme.SETTING_HEIGHT + (full * size - span) / 2,
                pitch, size);
        }

        private GridSetting.Cell cellAt(double mx, double my) {
            int column = (int) Math.floor((mx - left) / pitch);
            int row = (int) Math.floor((my - top) / pitch);
            return column >= 0 && column < size && row >= 0 && row < size
                ? new GridSetting.Cell(column, row) : null;
        }
    }

    private static int entryTop(int y, int index) {
        return y + GuiTheme.SETTING_HEIGHT + index * ENTRY_HEIGHT;
    }

    // Minus one over the name row.
    private static int entryAt(RankSetting<?> rank, double my, int y) {
        int index = (int) Math.floor((my - entryTop(y, 0)) / ENTRY_HEIGHT);
        return index >= 0 && index < rank.size() ? index : -1;
    }

    private static int optionTop(int y, int index) {
        return y + GuiTheme.SETTING_HEIGHT + index * OPTION_HEIGHT;
    }

    // Minus one over the name row.
    private static int optionAt(EnumSetting<?> choice, double my, int y) {
        int index = (int) Math.floor((my - optionTop(y, 0)) / OPTION_HEIGHT);
        return index >= 0 && index < choice.count() ? index : -1;
    }

    private static String tooltipOf(Setting<?> setting, Host host, boolean overWay, double my, int y) {
        return switch (setting) {
            case KeybindSetting bind when overWay -> bind.isHold() ? HOLD_HELP : SWITCH_HELP;
            case KeybindSetting bind -> BindCapture.HELP + KeyUse.alsoUsedBy(bind.getValue(), bind);
            case RankSetting<?> rank when entryAt(rank, my, y) >= 0 -> RANK_HELP;
            case GridSetting ignored when my >= y + GuiTheme.SETTING_HEIGHT -> GRID_HELP;
            case EnumSetting<?> choice when host.isOpen(choice) && optionAt(choice, my, y) >= 0 ->
                choice.descriptionOf(optionAt(choice, my, y));
            case ColorSetting color when host.isOpen(color) && overHex(my, y) -> HEX_HELP;
            default -> setting.getDescription();
        };
    }

    public static boolean isOver(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    private static double fraction(int x, int width, double mx) {
        int span = Math.max(1, width - 2 * PAD);
        return Math.clamp((mx - (x + PAD)) / span, 0, 1);
    }

    private static boolean overNumberValue(Font font, double mx, double my, NumberSetting n,
                                           int x, int y, int w) {
        int right = x + w - PAD;
        int left = right - font.width(numberText(font, n, w)) - 3;
        return mx >= left && mx <= right + 1 && my >= y && my < y + VALUE_BAND;
    }

    private static int roomBeside(Font font, String value, int w) {
        return w - 2 * PAD - font.width(value) - VALUE_GAP;
    }

    // The words after a number give way before the name beside it is cut short.
    private static String shortIfTight(Font font, String name, String whole, String bare, int w) {
        boolean fits = font.width(name) <= roomBeside(font, whole, w);
        return fits || !whole.startsWith(bare + " ") ? whole : bare;
    }

    private static String numberText(Font font, NumberSetting n, int w) {
        return shortIfTight(font, n.label(), n.getValueString(), n.write(n.getValue()), w);
    }

    private static int textTop(Setting<?> setting, int y) {
        return GuiTheme.textY(y, setting instanceof NumberSetting ? VALUE_BAND : GuiTheme.SETTING_HEIGHT);
    }

    private static void render(GuiGraphicsExtractor context, Font font, Setting<?> setting, boolean holdable,
                              int x, int y, int width, int mouseX, int mouseY,
                              boolean hoverAllowed, Host host) {
        int w = width;
        int h = rowHeight(setting, host);
        int ty = GuiTheme.textY(y, GuiTheme.SETTING_HEIGHT);
        int nameY = textTop(setting, y);
        boolean hovered = hoverAllowed && isOver(mouseX, mouseY, x, y, w, h);
        boolean overWay = hovered && holdable && overWayChip(font, (KeybindSetting) setting, host, mouseX, x, w);
        if (hovered) {
            host.setTooltip(tooltipOf(setting, host, overWay, mouseY, y));
            int washed = litInParts(setting) ? GuiTheme.SETTING_HEIGHT : h;
            if (mouseY < y + washed) {
                context.fill(x, y, x + w, y + washed, GuiTheme.HOVER_WASH);
                context.guiRenderState.up();
            }
        }
        int nameColor = hovered ? GuiTheme.text() : GuiTheme.textDim();

        switch (setting) {
            case BoolSetting b -> {
                context.text(font, trimEnd(font, b.label(), w - 2 * PAD - BOX - 4),
                    x + PAD, ty, nameColor, false);
                checkbox(context, x + w - PAD - BOX, y + (h - BOX) / 2, b.isOn());
            }
            case NumberSetting n -> {
                int room = roomBeside(font, numberText(font, n, w), w);
                context.text(font, trimEnd(font, n.label(), room), x + PAD, nameY, nameColor, false);
                renderNumber(context, font, n, x, y, w, mouseX, mouseY, hoverAllowed, host);
            }
            case KeybindSetting k -> {
                String label = keyLabel(k, host);
                int room = w - 2 * PAD - chipWidth(font, label) - 4;
                if (holdable) {
                    String way = wayLabel(k);
                    chip(context, font, wayChipRight(font, label, x, w), y, way, false, overWay);
                    room -= chipWidth(font, way) + CHIP_GAP;
                }
                context.text(font, trimEnd(font, k.label(), room), x + PAD, ty, nameColor, false);
                chip(context, font, x + w - PAD, y, label, host.isBinding(k), true);
            }
            case EnumSetting<?> e -> renderChoice(context, font, e, x, y, w, ty, nameColor, mouseX, mouseY,
                hoverAllowed, host);
            case ColorSetting c -> {
                context.text(font, trimEnd(font, c.label(), rainbowChipX(font, x, w) - 4 - x - PAD), x + PAD, ty,
                    nameColor, false);
                renderColor(context, font, c, x, y, w, hovered && overHex(mouseY, y), host);
            }
            case PickList<?> r -> {
                String count = String.valueOf(r.size());
                String value = shortIfTight(font, setting.label(), count + " chosen", count, w);
                context.text(font, trimEnd(font, setting.label(), roomBeside(font, value, w)), x + PAD, ty, nameColor,
                    false);
                context.text(font, value, x + w - PAD - font.width(value), ty,
                    GuiTheme.accentText(), false);
            }
            case TextSetting t -> renderText(context, font, t, x, y, w, nameColor, ty, host);
            case RankSetting<?> r -> {
                context.text(font, trimEnd(font, setting.label(), w - 2 * PAD), x + PAD, ty, nameColor, false);
                renderRank(context, font, r, x, y, w, mouseX, mouseY, hoverAllowed);
            }
            case GridSetting g -> {
                String size = g.size() + GuiTheme.CROSS + g.size();
                context.text(font, trimEnd(font, g.label(), roomBeside(font, size, w)),
                    x + PAD, ty, nameColor, false);
                context.text(font, size, x + w - PAD - font.width(size), ty, GuiTheme.accentText(), false);
                renderGrid(context, g, x, y, w, mouseX, mouseY, hoverAllowed);
            }
            case ActionSetting a -> renderAction(context, font, a, x, w, ty, nameColor, hovered);
            default -> context.text(font, setting.label(), x + PAD, ty, nameColor, false);
        }
    }

    private static void renderGrid(GuiGraphicsExtractor context, GridSetting grid, int x, int y, int w,
                                   int mouseX, int mouseY, boolean hoverAllowed) {
        GridBox box = GridBox.of(grid, x, y, w);
        GridSetting.Cell over = hoverAllowed ? box.cellAt(mouseX, mouseY) : null;
        int cell = Math.max(1, box.pitch() - CELL_GAP);
        for (int row = 0; row < grid.size(); row++) {
            for (int column = 0; column < grid.size(); column++) {
                int left = box.left() + column * box.pitch();
                int top = box.top() + row * box.pitch();
                boolean lit = over != null && over.column() == column && over.row() == row;
                int colour = grid.isOn(column, row)
                    ? (lit ? GuiTheme.accentText() : GuiTheme.accent())
                    : (lit ? GuiTheme.bgRowHover() : GuiTheme.bgRow());
                RenderUtil.roundedRect(context, left, top, left + cell, top + cell, 1, colour);
            }
        }
        context.guiRenderState.up();
        int middle = grid.size() / 2;
        int dotX = box.left() + middle * box.pitch() + (cell - MIDDLE_DOT) / 2;
        int dotY = box.top() + middle * box.pitch() + (cell - MIDDLE_DOT) / 2;
        context.fill(dotX, dotY, dotX + MIDDLE_DOT, dotY + MIDDLE_DOT,
            grid.isOn(middle, middle) ? GuiTheme.contrastText(GuiTheme.accent()) : GuiTheme.textFaint());
    }

    private static void renderAction(GuiGraphicsExtractor context, Font font, ActionSetting action,
                                     int x, int w, int ty, int nameColor, boolean hovered) {
        boolean armed = action.isArmed();
        int room = w - 2 * PAD - font.width(PRESS_MARK) - 4;
        String result = action.result();
        if (result != null) {
            float strength = action.resultStrength();
            RenderUtil.tick(context, x + PAD, ty + 1, ColorUtil.fade(GuiTheme.GREEN, strength));
            context.text(font, trimEnd(font, result, room - TICK_ROOM), x + PAD + TICK_ROOM, ty,
                ColorUtil.lerp(nameColor, GuiTheme.GREEN, strength), false);
        } else {
            String label = armed ? "Click again to " + action.confirmWords() : action.label();
            context.text(font, trimEnd(font, label, room), x + PAD, ty,
                armed ? GuiTheme.RED_TEXT : nameColor, false);
        }
        int markColor = armed ? GuiTheme.RED_TEXT : hovered ? GuiTheme.accentText() : GuiTheme.textFaint();
        context.text(font, PRESS_MARK, x + w - PAD - font.width(PRESS_MARK), ty, markColor, false);
    }

    private static void renderRank(GuiGraphicsExtractor context, Font font, RankSetting<?> rank,
                                   int x, int y, int w, int mouseX, int mouseY, boolean hoverAllowed) {
        int boxX = x + w - PAD - BOX;
        for (int i = 0; i < rank.size(); i++) {
            int top = entryTop(y, i);
            boolean on = rank.get(i).on();
            boolean over = hoverAllowed && isOver(mouseX, mouseY, x, top, w, ENTRY_HEIGHT);
            if (over) {
                context.fill(x, top, x + w, top + ENTRY_HEIGHT, GuiTheme.HOVER_WASH);
                context.guiRenderState.up();
            }
            grip(context, x + PAD, top + (ENTRY_HEIGHT - GRIP_HEIGHT) / 2,
                over ? GuiTheme.text() : GuiTheme.textFaint());
            int textX = x + PAD + GRIP_WIDTH + 4;
            ItemStack icon = rank.icon(i);
            if (icon != null) {
                int iconY = top + (ENTRY_HEIGHT - ICON) / 2;
                context.item(icon, textX, iconY);
                if (!on) {
                    context.guiRenderState.up();
                    context.fill(textX, iconY, textX + ICON, iconY + ICON,
                        ColorUtil.withAlpha(GuiTheme.bgSetting(), OFF_VEIL));
                }
                textX += ICON + 3;
            }
            String label = trimEnd(font, rank.label(i), boxX - 4 - textX);
            context.text(font, label, textX, GuiTheme.textY(top, ENTRY_HEIGHT),
                on ? (over ? GuiTheme.text() : GuiTheme.textDim()) : GuiTheme.textFaint(), false);
            checkbox(context, boxX, top + (ENTRY_HEIGHT - BOX) / 2, on);
        }
    }

    private static void grip(GuiGraphicsExtractor context, int x, int y, int color) {
        for (int row = 0; row < GRIP_HEIGHT; row += 2) {
            for (int column = 0; column < GRIP_WIDTH; column += 2) {
                context.fill(x + column, y + row, x + column + 1, y + row + 1, color);
            }
        }
    }

    private static void renderNumber(GuiGraphicsExtractor context, Font font, NumberSetting n,
                                     int x, int y, int w, int mouseX, int mouseY,
                                     boolean hoverAllowed, Host host) {
        boolean editing = host.isEditing(n);
        boolean overValue = hoverAllowed && overNumberValue(font, mouseX, mouseY, n, x, y, w);
        int highlight = editing || overValue ? GuiTheme.accentText() : GuiTheme.text();
        int valueY = GuiTheme.textY(y, VALUE_BAND);
        int right = x + w - PAD;
        int valueX;
        int underlineX;
        if (editing) {
            int room = Math.max(12, roomBeside(font, n.label(), w));
            // A number being typed grows to the left. The caret stays put.
            int shown = Math.min(room, font.width(host.getEditField().get()));
            valueX = right - shown;
            host.getEditField().render(context, font, valueX, valueY, shown, highlight, true);
            // An empty box still needs a mark to aim at.
            underlineX = Math.min(valueX, right - 6);
        } else {
            String value = numberText(font, n, w);
            valueX = right - font.width(value);
            context.text(font, value, valueX, valueY, highlight, false);
            underlineX = valueX;
        }
        if (editing || overValue) {
            context.fill(underlineX, y + VALUE_BAND - 1, right, y + VALUE_BAND, GuiTheme.accentText());
        }

        int barY = y + GuiTheme.SETTING_HEIGHT - TRACK - 1;
        int barW = w - 2 * PAD;
        context.fill(x + PAD, barY, x + PAD + barW, barY + TRACK, GuiTheme.scrollThumb());
        context.guiRenderState.up();
        int fill = (int) (barW * n.getSliderFraction());
        if (fill > 0) {
            context.fill(x + PAD, barY, x + PAD + fill, barY + TRACK, GuiTheme.accent());
        }
        context.guiRenderState.up();
        int knob = Math.clamp(x + PAD + fill, x + PAD + 1, x + PAD + barW - 1);
        context.fill(knob - 1, barY - 1, knob + 2, barY + TRACK + 1, GuiTheme.accentText());
    }

    // The value and a mark that the row opens. An open row lists every choice below its name.
    private static void renderChoice(GuiGraphicsExtractor context, Font font, EnumSetting<?> choice, int x, int y,
                                     int w, int ty, int nameColor, int mouseX, int mouseY, boolean hoverAllowed,
                                     Host host) {
        boolean open = host.isOpen(choice);
        int markX = x + w - PAD - RenderUtil.CHEVRON_WIDTH;
        RenderUtil.chevron(context, markX, y + (GuiTheme.SETTING_HEIGHT - RenderUtil.CHEVRON_HEIGHT) / 2, !open,
            GuiTheme.textFaint());
        int valueRight = markX - 4;
        // The name gives way first and keeps half the row.
        String name = trimEnd(font, choice.label(), Math.max((w - 2 * PAD) / 2,
            valueRight - VALUE_GAP - font.width(choice.getValueString()) - x - PAD));
        context.text(font, name, x + PAD, ty, nameColor, false);
        String value = trimEnd(font, choice.getValueString(), valueRight - VALUE_GAP - x - PAD - font.width(name));
        context.text(font, value, valueRight - font.width(value), ty, GuiTheme.accentText(), false);
        if (!open) {
            return;
        }
        for (int i = 0; i < choice.count(); i++) {
            int top = optionTop(y, i);
            boolean over = hoverAllowed && isOver(mouseX, mouseY, x, top, w, OPTION_HEIGHT);
            boolean chosen = choice.isChosen(i);
            if (over) {
                context.fill(x, top, x + w, top + OPTION_HEIGHT, GuiTheme.HOVER_WASH);
                context.guiRenderState.up();
            }
            int dotX = x + PAD + OPTION_INSET;
            int dotY = top + (OPTION_HEIGHT - OPTION_DOT) / 2;
            context.fill(dotX, dotY, dotX + OPTION_DOT, dotY + OPTION_DOT,
                chosen ? GuiTheme.accent() : GuiTheme.scrollThumb());
            int labelX = dotX + OPTION_DOT + OPTION_GAP;
            context.text(font, trimEnd(font, choice.labelOf(i), x + w - PAD - labelX), labelX,
                GuiTheme.textY(top, OPTION_HEIGHT),
                chosen ? GuiTheme.accentText() : over ? GuiTheme.text() : GuiTheme.textDim(), false);
        }
    }

    // The rainbow toggle needs a visible control. Nobody finds a right click.
    private static final String RAINBOW_LABEL = "RGB";

    private static int rainbowChipWidth(Font font) {
        return font.width(RAINBOW_LABEL) + 6;
    }

    private static int rainbowChipX(Font font, int x, int w) {
        return x + w - PAD - BOX - 4 - rainbowChipWidth(font);
    }

    private static boolean overRainbowChip(Font font, double mx, double my, int x, int y, int w) {
        return isOver(mx, my, rainbowChipX(font, x, w), y, rainbowChipWidth(font), GuiTheme.SETTING_HEIGHT);
    }

    private static int barTop(int y, int index) {
        return y + GuiTheme.SETTING_HEIGHT + 1 + index * BAR_PITCH;
    }

    // The line under the three bars.
    private static int hexTop(int y) {
        return barTop(y, COLOR_BARS);
    }

    private static boolean overHex(double my, int y) {
        return my >= hexTop(y) && my < hexTop(y) + HEX_HEIGHT;
    }

    // Each bar owns the gap beneath it.
    private static int barIndex(double my, int y) {
        double offset = (my - barTop(y, HUE_CHANNEL)) / BAR_PITCH;
        return (int) Math.clamp(offset, 0, COLOR_BARS - 1);
    }

    private static void setChannel(ColorSetting c, int channel, float amount) {
        switch (channel) {
            case SATURATION_CHANNEL -> c.setSaturation(amount);
            case BRIGHTNESS_CHANNEL -> c.setBrightness(amount);
            default -> c.setHue(amount * 360f);
        }
    }

    // The line of a colour holds the rainbow switch and a swatch. The three bars and the code
    // only show whilst the row lies open.
    private static void renderColor(GuiGraphicsExtractor context, Font font, ColorSetting c,
                                    int x, int y, int w, boolean hexLit, Host host) {
        int chipX = rainbowChipX(font, x, w);
        int chipW = rainbowChipWidth(font);
        int boxY = y + (GuiTheme.SETTING_HEIGHT - BOX) / 2;
        RenderUtil.roundedBorderedRect(context, chipX, boxY, chipX + chipW, boxY + BOX, 2,
            c.isRainbow() ? GuiTheme.accentOn(GuiTheme.bgSetting(), 0.7f) : GuiTheme.bgRow(),
            c.isRainbow() ? GuiTheme.accent() : GuiTheme.edge());
        context.guiRenderState.up();
        context.text(font, RAINBOW_LABEL, chipX + 3, boxY + (BOX - GuiTheme.TEXT_HEIGHT) / 2,
            c.isRainbow() ? GuiTheme.text() : GuiTheme.textFaint(), false);

        RenderUtil.roundedBorderedRect(context, x + w - PAD - BOX, boxY, x + w - PAD, boxY + BOX, 2,
            c.getColor(), host.isOpen(c) ? GuiTheme.accentText() : GuiTheme.outline());
        if (!host.isOpen(c)) {
            return;
        }
        int barX = x + PAD;
        int barW = w - 2 * PAD;
        RenderUtil.hueBar(context, barX, barTop(y, HUE_CHANNEL), barW, BAR_HEIGHT);
        ramp(context, barX, barTop(y, SATURATION_CHANNEL), barW,
            ColorUtil.hsv(0f, 0f, c.getBrightness()),
            ColorUtil.hsv(c.getHue(), 1f, c.getBrightness()));
        ramp(context, barX, barTop(y, BRIGHTNESS_CHANNEL), barW, 0xFF000000,
            ColorUtil.hsv(c.getHue(), c.getSaturation(), 1f));
        context.guiRenderState.up();
        // A colour that goes round the wheel has no one code and no place on a bar.
        if (c.isRainbow()) {
            return;
        }
        int marker = c.getColor();
        barCursor(context, barX, barTop(y, HUE_CHANNEL), barW, c.getHue() / 360f, marker);
        barCursor(context, barX, barTop(y, SATURATION_CHANNEL), barW, c.getSaturation(), marker);
        barCursor(context, barX, barTop(y, BRIGHTNESS_CHANNEL), barW, c.getBrightness(), marker);

        int hexY = GuiTheme.textY(hexTop(y), HEX_HEIGHT);
        context.text(font, HEX_LABEL, barX, hexY, GuiTheme.textFaint(), false);
        if (host.isEditing(c)) {
            int room = font.width(WIDEST_HEX) + 2;
            host.getEditField().render(context, font, x + w - PAD - room, hexY, room, GuiTheme.accentText(), true);
        } else {
            context.text(font, c.hex(), x + w - PAD - font.width(c.hex()), hexY,
                hexLit ? GuiTheme.accentText() : GuiTheme.textDim(), false);
        }
    }

    // The vanilla gradient fill only runs top to bottom.
    private static void ramp(GuiGraphicsExtractor context, int x, int y, int width,
                             int from, int to) {
        int band = 2;
        int last = Math.max(1, width - band);
        for (int i = 0; i < width; i += band) {
            int end = Math.min(width, i + band);
            context.fill(x + i, y, x + end, y + BAR_HEIGHT,
                ColorUtil.lerp(from, to, (float) i / last));
        }
    }

    private static void barCursor(GuiGraphicsExtractor context, int x, int y, int width,
                                  float fraction, int color) {
        int at = Math.clamp(x + (int) (width * fraction), x, x + width - 1);
        context.fill(at - 1, y - 1, at + 2, y + BAR_HEIGHT + 1, 0xFFFFFFFF);
        context.guiRenderState.up();
        context.fill(at, y, at + 1, y + BAR_HEIGHT, color);
    }

    private static void renderText(GuiGraphicsExtractor context, Font font, TextSetting t,
                                   int x, int y, int w, int nameColor, int ty, Host host) {
        // The name gives way first. The value keeps at least half the row.
        String name = trimEnd(font, t.label(), (w - 2 * PAD) / 2);
        context.text(font, name, x + PAD, ty, nameColor, false);
        boolean editing = host.isEditing(t);
        int room = roomBeside(font, name, w);
        if (editing) {
            host.getEditField().render(context, font, x + w - PAD - room, ty, room,
                GuiTheme.accentText(), true);
            return;
        }
        String value = t.isBlank() ? "click to type" : t.getValue();
        // Long text keeps its tail visible.
        while (font.width(value) > room && value.length() > 2) {
            value = value.substring(1);
        }
        context.text(font, value, x + w - PAD - font.width(value), ty,
            t.isBlank() ? GuiTheme.textFaint() : GuiTheme.text(), false);
    }

    public static int blockHeight(SettingBlock block, Host host) {
        return rowsHeight(block, layout(block), host) + (ResetFoot.shows(block) ? GuiTheme.SETTING_HEIGHT : 0);
    }

    private static int rowsHeight(SettingBlock block, Layout layout, Host host) {
        int height = 4;
        for (int i = 0; i < block.rows(); i++) {
            if (layout.shown[i]) {
                height += rowHeight(block.row(i), host);
            }
        }
        return height;
    }

    // A row is shown whilst it is visible and no setting above it in its family is folded. A
    // module's bind comes last and always shows.
    private record Layout(int[] indent, boolean[] shown, boolean[] parent) {
    }

    // A sub option only steps in whilst it follows its parent or sibling
    // directly and reads as its own row otherwise.
    private static Layout layout(SettingBlock block) {
        int count = block.rows();
        Layout layout = new Layout(new int[count], new boolean[count], new boolean[count]);
        List<Setting<?>> open = new ArrayList<>();
        List<Integer> openAt = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            Setting<?> setting = block.row(i);
            if (setting == block.bind()) {
                layout.shown[i] = true;
                continue;
            }
            if (!setting.isVisible()) {
                continue;
            }
            int depth = open.indexOf(setting.getParent()) + 1;
            while (open.size() > depth) {
                open.removeLast();
                openAt.removeLast();
            }
            layout.indent[i] = depth * SUB_INDENT;
            layout.shown[i] = open.stream().noneMatch(Setting::isFolded);
            if (depth > 0) {
                layout.parent[openAt.get(depth - 1)] = true;
            }
            open.add(setting);
            openAt.add(i);
        }
        return layout;
    }

    private static void foldMarker(GuiGraphicsExtractor context, Setting<?> setting, int x, int y,
                                   int w, int h, int mouseX, int mouseY, boolean hoverAllowed) {
        boolean rowHovered = hoverAllowed && isOver(mouseX, mouseY, x, y, w, h);
        boolean hovered = rowHovered && mouseX < x + FOLD_ZONE;
        if (rowHovered) {
            context.fill(x, y, x + FOLD_ZONE, y + h, GuiTheme.HOVER_WASH);
            context.guiRenderState.up();
        }
        RenderUtil.chevron(context, x + 1, y + (GuiTheme.SETTING_HEIGHT - RenderUtil.CHEVRON_HEIGHT) / 2,
            setting.isFolded(), hovered ? GuiTheme.text() : GuiTheme.textFaint());
    }

    private static void subGuide(GuiGraphicsExtractor context, int x, int y, int indent, int h) {
        int guideX = x + PAD + indent - SUB_INDENT + 1;
        context.fill(guideX, y, guideX + 1, y + h, GuiTheme.accentOn(GuiTheme.bgSetting(), 0.45f));
        context.guiRenderState.up();
    }

    public static int blockContentX(int rowX) {
        return rowX + INDENT + 3;
    }

    public static int blockContentWidth(int rowW) {
        return rowW - INDENT - 5;
    }

    // The rows are drawn in the font a click measures them with.
    public static void renderBlock(GuiGraphicsExtractor context, SettingBlock block,
                                   int rowX, int rowY, int rowW, int mouseX, int mouseY,
                                   boolean hoverAllowed, Host host) {
        Font font = ClientFonts.gui();
        int cx = blockContentX(rowX);
        int cw = blockContentWidth(rowW);
        Layout layout = layout(block);
        ResetMarks.Strip strip = new ResetMarks.Strip(block, layout.shown, rowX, cx + cw);
        int x = rowX + INDENT;
        int right = rowX + rowW - 2;
        int bottom = rowY + rowsHeight(block, layout, host) + (strip.hasFoot() ? GuiTheme.SETTING_HEIGHT : 0) - 2;
        RenderUtil.roundedRect(context, x, rowY, right, bottom, GuiTheme.CORNER,
            GuiTheme.bgSetting(), false, true);
        context.fill(x, rowY, x + 1, bottom, GuiTheme.accentOn(GuiTheme.bgSetting(), 0.55f));
        context.guiRenderState.up();

        int y = rowY + 2;
        for (int i = 0; i < block.rows(); i++) {
            if (!layout.shown[i]) {
                continue;
            }
            Setting<?> setting = block.row(i);
            int h = rowHeight(setting, host);
            int indent = layout.indent[i];
            if (indent > 0) {
                subGuide(context, cx, y, indent, h);
            }
            int sx = cx + indent;
            int sw = cw - indent;
            if (layout.parent[i]) {
                foldMarker(context, setting, sx, y, sw, h, mouseX, mouseY, hoverAllowed);
                sx += FOLD_ZONE;
                sw -= FOLD_ZONE;
            }
            strip.wash(context, i, sx, y, sw, h);
            render(context, font, setting, block.holdable(setting), sx, y, sw, mouseX, mouseY, hoverAllowed, host);
            strip.mark(context, i, y, h, textTop(setting, y), mouseX, mouseY, hoverAllowed, host);
            y += h;
        }
        if (strip.hasFoot()) {
            ResetFoot.render(context, font, strip, y, cx, cw, mouseX, mouseY, hoverAllowed, host);
        }
    }

    // A middle press waits whilst a drag holds a value because the drag would write over the reset
    // on the next frame.
    public static boolean clickBlock(SettingBlock block, double mx, double my, int rowX, int rowY,
                                     int rowW, int button, Host host, Drag drag) {
        int cx = blockContentX(rowX);
        int cw = blockContentWidth(rowW);
        int y = rowY + 2;
        Layout layout = layout(block);
        for (int i = 0; i < block.rows(); i++) {
            if (!layout.shown[i]) {
                continue;
            }
            Setting<?> setting = block.row(i);
            int h = rowHeight(setting, host);
            if (ResetMarks.inZone(mx, my, rowX, y)) {
                if (!drag.isActive()) {
                    new ResetMarks.Strip(block, layout.shown, rowX, cx + cw).press(i, button);
                }
                return true;
            }
            if (isOver(mx, my, cx, y, cw, h)) {
                // The gutter beside a sub option still belongs to its row.
                int sx = cx + layout.indent[i];
                if (layout.parent[i]) {
                    if (mx < sx + FOLD_ZONE) {
                        setting.setFolded(!setting.isFolded());
                        OfflineClient.INSTANCE.getConfigManager().saveSoon();
                        return true;
                    }
                    sx += FOLD_ZONE;
                }
                if (InputUtil.isMiddle(button)) {
                    if (!drag.isActive()) {
                        ResetMarks.middle(block, setting);
                    }
                    return true;
                }
                drag.indent = sx - cx;
                click(setting, block.holdable(setting), mx, my, sx, y, cw - (sx - cx), button, host, drag);
                return true;
            }
            y += h;
        }
        if (ResetFoot.shows(block) && ResetMarks.onLine(mx, my, rowX, cx + cw, y, GuiTheme.SETTING_HEIGHT)) {
            ResetFoot.press(block, button, mx, cx + cw);
            return true;
        }
        return false;
    }

    private static String keyLabel(KeybindSetting bind, Host host) {
        return host.isBinding(bind) ? BindCapture.LISTENING : bind.getValueString();
    }

    private static String wayLabel(KeybindSetting bind) {
        return bind.isHold() ? HOLD_LABEL : SWITCH_LABEL;
    }

    private static int chipWidth(Font font, String label) {
        return font.width(label) + 8;
    }

    private static int wayChipRight(Font font, String keyLabel, int x, int w) {
        return x + w - PAD - chipWidth(font, keyLabel) - CHIP_GAP;
    }

    private static boolean overWayChip(Font font, KeybindSetting bind, Host host, double mx, int x, int w) {
        int right = wayChipRight(font, keyLabel(bind, host), x, w);
        return mx >= right - chipWidth(font, wayLabel(bind)) && mx < right;
    }

    private static void chip(GuiGraphicsExtractor context, Font font, int right, int y,
                             String label, boolean listening, boolean lit) {
        int h = GuiTheme.SETTING_HEIGHT - 4;
        int left = right - chipWidth(font, label);
        int top = y + 2;
        RenderUtil.roundedRect(context, left, top, right, top + h, 2,
            listening ? GuiTheme.accentOn(GuiTheme.bgRow(), 0.5f) : lit ? GuiTheme.bgRowHover() : GuiTheme.bgRow());
        context.guiRenderState.up();
        context.text(font, label, left + 4, GuiTheme.textY(top, h),
            listening ? GuiTheme.accentText() : lit ? GuiTheme.text() : GuiTheme.textDim(), false);
    }

    // The hit test has already been done by the caller. Each kind of row says whether the press
    // changed something worth saving.
    private static void click(Setting<?> setting, boolean holdable, double mx, double my, int x, int y,
                              int width, int button, Host host, Drag drag) {
        if (!InputUtil.isLeft(button) && !InputUtil.isRight(button)) {
            return;
        }
        boolean left = InputUtil.isLeft(button);
        boolean changed = switch (setting) {
            case KeybindSetting k -> clickBind(k, holdable, mx, x, width, host);
            case BoolSetting b -> {
                b.toggle();
                yield true;
            }
            case NumberSetting n -> clickNumber(n, left, mx, my, x, y, width, host, drag);
            case EnumSetting<?> e -> clickChoice(e, left, my, y, host);
            case ColorSetting c -> clickColor(c, left, mx, my, x, y, width, host, drag);
            case PickList<?> r -> {
                host.openPicker(r);
                yield true;
            }
            case TextSetting t -> {
                host.startEditing(t);
                yield false;
            }
            case RankSetting<?> r -> clickRank(r, left, my, y, drag);
            case GridSetting g -> clickGrid(g, left, mx, my, x, y, width, drag);
            // Whatever the action changes saves itself. The row holds nothing.
            case ActionSetting a -> {
                a.press();
                yield false;
            }
            default -> true;
        };
        if (changed) {
            OfflineClient.INSTANCE.getConfigManager().saveSoon();
        }
    }

    private static boolean clickBind(KeybindSetting bind, boolean holdable, double mx, int x, int width,
                                     Host host) {
        if (holdable && overWayChip(ClientFonts.gui(), bind, host, mx, x, width)) {
            bind.setHold(!bind.isHold());
            return true;
        }
        host.startListening(bind);
        return false;
    }

    private static boolean clickNumber(NumberSetting number, boolean left, double mx, double my, int x, int y,
                                       int width, Host host, Drag drag) {
        if (left && overNumberValue(ClientFonts.gui(), mx, my, number, x, y, width)) {
            host.startEditing(number);
            return false;
        }
        number.beginSlider();
        drag.slider = number;
        number.setFromSlider(fraction(x, width, mx));
        return true;
    }

    // A right press steps to the next choice without opening the list.
    private static boolean clickChoice(EnumSetting<?> choice, boolean left, double my, int y, Host host) {
        int option = host.isOpen(choice) ? optionAt(choice, my, y) : -1;
        if (option >= 0) {
            choice.choose(option);
        } else if (!left) {
            choice.cycle(true);
            return true;
        }
        host.toggleOpen(choice);
        return option >= 0;
    }

    private static boolean clickColor(ColorSetting color, boolean left, double mx, double my, int x, int y,
                                      int width, Host host, Drag drag) {
        if (!left || overRainbowChip(ClientFonts.gui(), mx, my, x, y, width)) {
            color.setRainbow(!color.isRainbow());
            return true;
        }
        if (my < y + GuiTheme.SETTING_HEIGHT) {
            host.toggleOpen(color);
            return false;
        }
        if (overHex(my, y)) {
            if (!color.isRainbow()) {
                host.startEditing(color);
            }
            return false;
        }
        color.setRainbow(false);
        drag.color = color;
        drag.channel = barIndex(my, y);
        setChannel(color, drag.channel, (float) fraction(x, width, mx));
        return true;
    }

    // A left press waits to see whether it becomes a drag. Release decides.
    private static boolean clickRank(RankSetting<?> rank, boolean left, double my, int y, Drag drag) {
        int index = entryAt(rank, my, y);
        if (index < 0) {
            return false;
        }
        if (left) {
            drag.grab(rank, index, my, entryTop(y, 0));
            return false;
        }
        rank.toggle(index);
        return true;
    }

    // A left press on a cell paints the opposite of what it lands on and a right press rubs
    // out. Release saves the stroke.
    private static boolean clickGrid(GridSetting grid, boolean left, double mx, double my, int x, int y,
                                     int width, Drag drag) {
        if (my < y + GuiTheme.SETTING_HEIGHT) {
            grid.cycleSize(left);
            return true;
        }
        GridBox box = GridBox.of(grid, x, y, width);
        GridSetting.Cell cell = box.cellAt(mx, my);
        if (cell != null) {
            boolean paint = left && !grid.isOn(cell.column(), cell.row());
            grid.set(cell.column(), cell.row(), paint);
            drag.paint(grid, box, cell, paint);
        }
        return false;
    }

    // Empty where not even one letter fits before the mark.
    public static String trimEnd(Font font, String text, int room) {
        if (font.width(text) <= room) {
            return text;
        }
        for (int end = text.length() - 1; end > 0; end--) {
            String cut = text.substring(0, end).stripTrailing() + ELLIPSIS;
            if (font.width(cut) <= room) {
                return cut;
            }
        }
        return "";
    }

    private static void checkbox(GuiGraphicsExtractor context, int x, int y, boolean on) {
        RenderUtil.roundedBorderedRect(context, x, y, x + BOX, y + BOX, 2,
            on ? GuiTheme.accent() : GuiTheme.bgSetting(), on ? GuiTheme.accent() : GuiTheme.textFaint());
        context.guiRenderState.up();
        if (on) {
            RenderUtil.tick(context, x + 2, y + 2, GuiTheme.contrastText(GuiTheme.accent()));
        }
    }
}
