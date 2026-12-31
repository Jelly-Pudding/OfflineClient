package com.jellypudding.offlineclient.gui;

import com.jellypudding.offlineclient.OfflineClient;
import com.jellypudding.offlineclient.render.ClientFonts;
import com.jellypudding.offlineclient.setting.ActionSetting;
import com.jellypudding.offlineclient.setting.Bind;
import com.jellypudding.offlineclient.setting.BoolSetting;
import com.jellypudding.offlineclient.setting.ColorSetting;
import com.jellypudding.offlineclient.setting.Defaults;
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
import java.util.function.IntFunction;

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
    private static final int CHIP_PAD = 8;
    private static final String RANK_HELP =
        "Drag a row up or down to change the order. Click it to switch it on or off.";
    private static final String GRID_HELP =
        "Click or drag to paint cells. Right click rubs them out.";
    private static final String HEX_HELP =
        "Click to type the colour as a hex code such as " + ColorSetting.HEX_MARK + "33CCFF. The code can be"
            + " copied there and pasted into another colour.";
    private static final String ELLIPSIS = "…";
    // From one line of a name to the next where it runs on.
    private static final int NAME_PITCH = 9;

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

        // A list asks for the height of its blocks many times a frame. The host works each one
        // out once and keeps it until it is told to forget.
        int heightOf(SettingBlock block, int rowW);

        // Every frame says this before it lays anything out and a press on a block says it too.
        void forgetHeights();
    }

    // A slider or colour bar keeps following the mouse even when it leaves the row.
    public static final class Drag {

        private final boolean history;
        private Runnable finish;

        public Drag() {
            this(false);
        }

        Drag(boolean history) {
            this.history = history;
        }

        private NumberSetting slider;
        private ColorSetting color;
        private int channel;

        private RankSetting<?> rank;
        private int rankIndex;
        private int rankWidth;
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

        private void grab(RankSetting<?> setting, int index, int width, double mouseY, int top) {
            rank = setting;
            rankIndex = index;
            rankWidth = width;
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

        // An entry changes places with its neighbour once the pointer has left it and would lie on
        // it again afterwards. Two entries of unlike height would swap back and forth otherwise.
        private void followRank(int mouseY) {
            travelled |= Math.abs(mouseY - pressY) > DRAG_SLOP;
            if (!travelled) {
                return;
            }
            Font font = ClientFonts.gui();
            for (int step = 0; step < rank.size(); step++) {
                Stack entries = Entries.of(font, rank, rankWidth).stack();
                double top = firstTop + entries.top(rankIndex);
                int own = entries.height(rankIndex);
                if (rankIndex + 1 < rank.size()
                    && mouseY >= top + Math.max(own, entries.height(rankIndex + 1))) {
                    rank.move(rankIndex, rankIndex + 1);
                    rankIndex++;
                } else if (rankIndex > 0 && mouseY < top - Math.max(0, entries.height(rankIndex - 1) - own)) {
                    rank.move(rankIndex, rankIndex - 1);
                    rankIndex--;
                } else {
                    return;
                }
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
            if (finish != null) {
                Runnable done = finish;
                finish = null;
                done.run();
            }
        }
    }

    // How the words of a row are set in a row this wide. The lines above stand over the line that
    // holds the value. Beside is the part that shares that line. A tight row sets its value the
    // narrow way. A number leaves its unit out and a bind stacks its two chips.
    private record Name(List<String> above, String beside, boolean tight) {

        private int lift() {
            return above.size() * NAME_PITCH;
        }

        private Name tightly() {
            return new Name(above, beside, true);
        }
    }

    private static Name nameOf(Font font, Setting<?> setting, boolean holdable, int w, Host host) {
        String label = setting.label();
        int whole = w - 2 * PAD;
        return switch (setting) {
            case BoolSetting ignored -> hugged(font, label, whole - BOX - 4, whole);
            case NumberSetting n -> beside(font, label, roomBeside(numberWidth(font, n, false), w),
                roomBeside(numberWidth(font, n, n.hasUnitWord()), w), whole);
            case KeybindSetting k -> bindName(font, label, k, holdable, w, host);
            case EnumSetting<?> e -> over(font, label, choiceRoom(font, e, w), whole);
            case ColorSetting ignored -> over(font, label, rainbowChipX(font, 0, w) - 4 - PAD, whole);
            case PickList<?> list -> beside(font, label, roomBeside(font.width(countText(list, false)), w),
                roomBeside(font.width(countText(list, true)), w), whole);
            case TextSetting ignored -> over(font, label, whole / 2, whole);
            case GridSetting g -> beside(font, label, roomBeside(font.width(sizeText(g)), w), whole);
            case ActionSetting a -> hugged(font, actionText(a), whole - tickRoom(a) - font.width(PRESS_MARK) - 4,
                whole - tickRoom(a));
            default -> beside(font, label, whole, whole);
        };
    }

    private static Name beside(Font font, String label, int room, int whole) {
        return beside(font, label, room, room, whole);
    }

    // A name too long for the room beside its value runs on over lines of its own and its last
    // line shares the line of the value where it fits. The tight room is what the value leaves
    // once it is set the narrow way. A value gives way like that before a name takes one more
    // line.
    private static Name beside(Font font, String label, int room, int tightRoom, int whole) {
        int width = font.width(label);
        if (width <= room || width <= tightRoom) {
            return new Name(List.of(), label, width > room);
        }
        List<String> lines = RenderUtil.wrapBreaking(font, label, whole);
        int last = font.width(lines.getLast());
        if (last <= room || last <= tightRoom) {
            return new Name(lines.subList(0, lines.size() - 1), lines.getLast(), last > room);
        }
        return new Name(lines, "", false);
    }

    // A mark such as a checkbox looks lost on a line of its own. The name breaks where the room
    // beside the mark ends unless that takes more lines than it saves.
    private static Name hugged(Font font, String label, int room, int whole) {
        Name name = beside(font, label, room, whole);
        if (!name.beside().isEmpty() || name.above().isEmpty()) {
            return name;
        }
        List<String> lines = RenderUtil.wrap(font, label, room);
        boolean fits = lines.stream().allMatch(line -> font.width(line) <= room);
        return fits && lines.size() - 1 <= name.above().size()
            ? new Name(lines.subList(0, lines.size() - 1), lines.getLast(), false) : name;
    }

    // A name that does not fit beside a wide value stands over it and the value keeps its line.
    private static Name over(Font font, String label, int room, int whole) {
        return font.width(label) <= room ? new Name(List.of(), label, false)
            : new Name(RenderUtil.wrapBreaking(font, label, whole), "", false);
    }

    // The key and the way it is used stand side by side whilst the row has the room for both. In
    // a narrow row the way goes up beside the name and the key keeps a line of its own.
    private static Name bindName(Font font, String label, KeybindSetting bind, boolean holdable, int w,
                                 Host host) {
        int whole = w - 2 * PAD;
        int key = chipWidth(font, keyLines(font, bind, host, w));
        if (!holdable) {
            return over(font, label, whole - key - 4, whole);
        }
        // The wider of the two ways. A click on the chip then moves nothing else.
        int way = Math.max(chipWidth(font, SWITCH_LABEL), chipWidth(font, HOLD_LABEL));
        if (key + CHIP_GAP + way <= whole) {
            return over(font, label, whole - key - CHIP_GAP - way - 4, whole);
        }
        return over(font, label, whole - way - 4, whole).tightly();
    }

    // What is left of the row once the widest of the choices and the mark stand at its end. The
    // name then keeps its place whichever of them is chosen.
    private static int choiceRoom(Font font, EnumSetting<?> choice, int w) {
        int widest = 0;
        for (int i = 0; i < choice.count(); i++) {
            widest = Math.max(widest, font.width(choice.labelOf(i)));
        }
        return w - 2 * PAD - RenderUtil.CHEVRON_WIDTH - 4 - VALUE_GAP - widest;
    }

    private static String countText(PickList<?> list, boolean bare) {
        return bare ? String.valueOf(list.size()) : list.size() + " chosen";
    }

    private static String sizeText(GridSetting grid) {
        return grid.size() + GuiTheme.CROSS + grid.size();
    }

    // Whilst an action waits for its second click or shows what it did those words stand in
    // place of its name.
    private static String actionText(ActionSetting action) {
        String result = action.result();
        if (result != null) {
            return result;
        }
        return action.isArmed() ? "Click again to " + action.confirmWords() : action.label();
    }

    // A tick stands before the words that say what an action did.
    private static int tickRoom(ActionSetting action) {
        return action.result() == null ? 0 : TICK_ROOM;
    }

    // The row from the line that holds its value down.
    private static int lineHeight(Font font, Setting<?> setting, Name name, int w, Host host) {
        return switch (setting) {
            case ColorSetting color when host.isOpen(color) ->
                GuiTheme.SETTING_HEIGHT + COLOR_BARS * BAR_PITCH + HEX_HEIGHT + OPEN_MARGIN;
            case EnumSetting<?> choice -> optionsTop(font, choice, name.beside(), 0, w)
                + (host.isOpen(choice) ? options(font, choice, w).height() + OPEN_MARGIN : 0);
            case RankSetting<?> rank -> GuiTheme.SETTING_HEIGHT + Entries.of(font, rank, w).stack().height();
            case GridSetting grid -> GuiTheme.SETTING_HEIGHT + grid.size() * cellPitch(grid.size()) + GRID_MARGIN;
            case KeybindSetting bind -> (name.tight() ? 2 : 1) * GuiTheme.SETTING_HEIGHT
                + (keyLines(font, bind, host, w).size() - 1) * NAME_PITCH;
            default -> GuiTheme.SETTING_HEIGHT;
        };
    }

    // What a pointer over the row lights. A row with parts of its own under its first line lights
    // those one by one.
    private static int headHeight(Font font, Setting<?> setting, Name name, int w, int line) {
        return switch (setting) {
            case EnumSetting<?> choice -> optionsTop(font, choice, name.beside(), 0, w);
            case RankSetting<?> ignored -> GuiTheme.SETTING_HEIGHT;
            case GridSetting ignored -> GuiTheme.SETTING_HEIGHT;
            case ColorSetting ignored -> GuiTheme.SETTING_HEIGHT;
            default -> line;
        };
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

    // Rows of text one under the other. A row that runs on is taller than the rest and each row
    // is known by where it ends.
    private record Stack(List<List<String>> lines, int[] ends) {

        private static Stack of(Font font, IntFunction<String> label, int count, int room, int oneLine) {
            List<List<String>> lines = new ArrayList<>();
            int[] ends = new int[count];
            int end = 0;
            for (int i = 0; i < count; i++) {
                List<String> row = RenderUtil.wrapBreaking(font, label.apply(i), room);
                lines.add(row);
                end += oneLine + Math.max(0, row.size() - 1) * NAME_PITCH;
                ends[i] = end;
            }
            return new Stack(lines, ends);
        }

        private int top(int index) {
            return index == 0 ? 0 : ends[index - 1];
        }

        private int height(int index) {
            return ends[index] - top(index);
        }

        private int height() {
            return ends.length == 0 ? 0 : ends[ends.length - 1];
        }

        // Minus one over the first row and under the last. The offset counts from the top of the
        // first.
        private int at(double offset) {
            for (int i = 0; offset >= 0 && i < ends.length; i++) {
                if (offset < ends[i]) {
                    return i;
                }
            }
            return -1;
        }
    }

    // The entries of a rank in a row this wide. The icons only show where every label has room
    // beside one.
    private record Entries(boolean icons, Stack stack) {

        private static Entries of(Font font, RankSetting<?> rank, int w) {
            int plain = w - 2 * PAD - GRIP_WIDTH - 4 - BOX - 4;
            int iconed = plain - ICON - 3;
            boolean icons = false;
            boolean roomy = true;
            for (int i = 0; i < rank.size(); i++) {
                icons |= rank.icon(i) != null;
                roomy &= font.width(rank.label(i)) <= iconed;
            }
            icons &= roomy;
            return new Entries(icons,
                Stack.of(font, rank::label, rank.size(), icons ? iconed : plain, ENTRY_HEIGHT));
        }
    }

    private static int entriesTop(int y) {
        return y + GuiTheme.SETTING_HEIGHT;
    }

    // The value of a choice in the lines it takes beside its name or under it.
    private static List<String> valueLines(Font font, EnumSetting<?> choice, String beside, int w) {
        return RenderUtil.wrapBreaking(font, choice.getValueString(),
            roomAfter(font, beside, w) - RenderUtil.CHEVRON_WIDTH - 4);
    }

    private static int optionsTop(Font font, EnumSetting<?> choice, String beside, int y, int w) {
        return y + GuiTheme.SETTING_HEIGHT
            + Math.max(0, valueLines(font, choice, beside, w).size() - 1) * NAME_PITCH;
    }

    private static Stack options(Font font, EnumSetting<?> choice, int w) {
        return Stack.of(font, choice::labelOf, choice.count(),
            w - 2 * PAD - OPTION_INSET - OPTION_DOT - OPTION_GAP, OPTION_HEIGHT);
    }

    private static String tooltipOf(Font font, Setting<?> setting, Name name, Host host, boolean overWay,
                                    double my, int y, int w) {
        return switch (setting) {
            case KeybindSetting bind when overWay -> bind.isHold() ? HOLD_HELP : SWITCH_HELP;
            case KeybindSetting bind -> BindCapture.HELP + KeyUse.alsoUsedBy(bind.getValue(), bind);
            case RankSetting<?> rank when Entries.of(font, rank, w).stack().at(my - entriesTop(y)) >= 0 -> RANK_HELP;
            case GridSetting ignored when my >= y + GuiTheme.SETTING_HEIGHT -> GRID_HELP;
            case EnumSetting<?> choice when host.isOpen(choice) -> {
                int option = options(font, choice, w).at(my - optionsTop(font, choice, name.beside(), y, w));
                yield option >= 0 ? choice.descriptionOf(option) : setting.getDescription();
            }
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

    private static boolean overNumberValue(Font font, double mx, double my, NumberSetting n, boolean bare,
                                           int x, int y, int w) {
        int right = x + w - PAD;
        int left = right - font.width(numberText(n, bare)) - 3;
        return mx >= left && mx <= right + 1 && my >= y && my < y + VALUE_BAND;
    }

    private static int roomBeside(Font font, String value, int w) {
        return roomBeside(font.width(value), w);
    }

    private static int roomBeside(int valueWidth, int w) {
        return w - 2 * PAD - valueWidth - VALUE_GAP;
    }

    // What a value has of its line. A name that stands over the line leaves it whole.
    private static int roomAfter(Font font, String name, int w) {
        return name.isEmpty() ? w - 2 * PAD : roomBeside(font, name, w);
    }

    // The room a number takes at the end of its row. That is the longest text its slider can
    // bring up. The name beside it then keeps its place whilst the slider moves.
    private static int numberWidth(Font font, NumberSetting n, boolean bare) {
        return Math.max(font.width(n.longestText(!bare)), font.width(numberText(n, bare)));
    }

    private static String numberText(NumberSetting n, boolean bare) {
        return bare ? n.write(n.getValue()) : n.getValueString();
    }

    private static int textTop(Setting<?> setting, int y) {
        return GuiTheme.textY(y, setting instanceof NumberSetting ? VALUE_BAND : GuiTheme.SETTING_HEIGHT);
    }

    private static void render(GuiGraphicsExtractor context, Font font, Setting<?> setting, Name name,
                               boolean holdable, int x, int top, int width, int mouseX, int mouseY,
                               boolean hoverAllowed, Host host) {
        int w = width;
        int line = lineHeight(font, setting, name, w, host);
        int h = name.lift() + line;
        // The line that holds the value. Everything a row draws below its name hangs from here.
        int y = top + name.lift();
        int ty = GuiTheme.textY(y, GuiTheme.SETTING_HEIGHT);
        int nameY = textTop(setting, y);
        boolean hovered = hoverAllowed && isOver(mouseX, mouseY, x, top, w, h);
        boolean overWay = hovered && holdable
            && overWayChip(font, (KeybindSetting) setting, name.tight(), host, mouseX, mouseY, x, y, w);
        if (hovered) {
            host.setTooltip(tooltipOf(font, setting, name, host, overWay, mouseY, y, w));
            int washed = name.lift() + headHeight(font, setting, name, w, line);
            if (mouseY < top + washed) {
                context.fill(x, top, x + w, top + washed, GuiTheme.HOVER_WASH);
                context.guiRenderState.up();
            }
        }
        int nameColor = hovered ? GuiTheme.text() : GuiTheme.textDim();
        int nameX = x + PAD;
        if (setting instanceof ActionSetting action) {
            nameColor = actionColor(action, nameColor);
            nameX += tickRoom(action);
        }
        for (int i = 0; i < name.above().size(); i++) {
            context.text(font, trimEnd(font, name.above().get(i), x + w - PAD - nameX), nameX,
                textTop(setting, top) + i * NAME_PITCH, nameColor, false);
        }
        String beside = name.beside();
        context.text(font, beside, nameX, nameY, nameColor, false);

        switch (setting) {
            case BoolSetting b -> checkbox(context, x + w - PAD - BOX, y + (line - BOX) / 2, b.isOn());
            case NumberSetting n ->
                renderNumber(context, font, n, beside, name.tight(), x, y, w, mouseX, mouseY, hoverAllowed, host);
            case KeybindSetting k -> {
                List<String> key = keyLines(font, k, host, w);
                if (holdable) {
                    chip(context, font, wayChipRight(font, key, name.tight(), x, w), y, List.of(wayLabel(k)), false,
                        overWay);
                }
                chip(context, font, x + w - PAD, name.tight() ? y + GuiTheme.SETTING_HEIGHT : y, key,
                    host.isBinding(k), true);
            }
            case EnumSetting<?> e ->
                renderChoice(context, font, e, beside, x, y, w, ty, mouseX, mouseY, hoverAllowed, host);
            case ColorSetting c -> renderColor(context, font, c, x, y, w, hovered && overHex(mouseY, y), host);
            case PickList<?> r -> {
                String value = countText(r, name.tight());
                context.text(font, value, x + w - PAD - font.width(value), ty, GuiTheme.accentText(), false);
            }
            case TextSetting t -> renderText(context, font, t, beside, x, w, ty, host);
            case RankSetting<?> r -> renderRank(context, font, r, x, y, w, mouseX, mouseY, hoverAllowed);
            case GridSetting g -> {
                String size = sizeText(g);
                context.text(font, size, x + w - PAD - font.width(size), ty, GuiTheme.accentText(), false);
                renderGrid(context, g, x, y, w, mouseX, mouseY, hoverAllowed);
            }
            case ActionSetting a ->
                renderAction(context, font, a, x, w, name.above().isEmpty() ? ty : textTop(setting, top), ty, hovered);
            default -> {
            }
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

    private static int actionColor(ActionSetting action, int nameColor) {
        if (action.result() != null) {
            return ColorUtil.lerp(nameColor, GuiTheme.GREEN, action.resultStrength());
        }
        return action.isArmed() ? GuiTheme.RED_TEXT : nameColor;
    }

    // The tick stands on the first line of the words and the mark on the last.
    private static void renderAction(GuiGraphicsExtractor context, Font font, ActionSetting action, int x, int w,
                                     int firstY, int ty, boolean hovered) {
        if (action.result() != null) {
            RenderUtil.tick(context, x + PAD, firstY + 1, ColorUtil.fade(GuiTheme.GREEN, action.resultStrength()));
        }
        int markColor = action.isArmed() ? GuiTheme.RED_TEXT : hovered ? GuiTheme.accentText() : GuiTheme.textFaint();
        context.text(font, PRESS_MARK, x + w - PAD - font.width(PRESS_MARK), ty, markColor, false);
    }

    private static void renderRank(GuiGraphicsExtractor context, Font font, RankSetting<?> rank,
                                   int x, int y, int w, int mouseX, int mouseY, boolean hoverAllowed) {
        Entries entries = Entries.of(font, rank, w);
        int boxX = x + w - PAD - BOX;
        for (int i = 0; i < rank.size(); i++) {
            int top = entriesTop(y) + entries.stack().top(i);
            int h = entries.stack().height(i);
            boolean on = rank.get(i).on();
            boolean over = hoverAllowed && isOver(mouseX, mouseY, x, top, w, h);
            if (over) {
                context.fill(x, top, x + w, top + h, GuiTheme.HOVER_WASH);
                context.guiRenderState.up();
            }
            grip(context, x + PAD, top + (h - GRIP_HEIGHT) / 2,
                over ? GuiTheme.text() : GuiTheme.textFaint());
            int textX = x + PAD + GRIP_WIDTH + 4;
            ItemStack icon = entries.icons() ? rank.icon(i) : null;
            if (icon != null) {
                int iconY = top + (h - ICON) / 2;
                context.item(icon, textX, iconY);
                if (!on) {
                    context.guiRenderState.up();
                    context.fill(textX, iconY, textX + ICON, iconY + ICON,
                        ColorUtil.withAlpha(GuiTheme.bgSetting(), OFF_VEIL));
                }
                textX += ICON + 3;
            }
            List<String> lines = entries.stack().lines().get(i);
            int textY = GuiTheme.textY(top, h - (lines.size() - 1) * NAME_PITCH);
            int colour = on ? (over ? GuiTheme.text() : GuiTheme.textDim()) : GuiTheme.textFaint();
            for (int line = 0; line < lines.size(); line++) {
                context.text(font, trimEnd(font, lines.get(line), boxX - 4 - textX), textX,
                    textY + line * NAME_PITCH, colour, false);
            }
            checkbox(context, boxX, top + (h - BOX) / 2, on);
        }
    }

    private static void grip(GuiGraphicsExtractor context, int x, int y, int color) {
        for (int row = 0; row < GRIP_HEIGHT; row += 2) {
            for (int column = 0; column < GRIP_WIDTH; column += 2) {
                context.fill(x + column, y + row, x + column + 1, y + row + 1, color);
            }
        }
    }

    private static void renderNumber(GuiGraphicsExtractor context, Font font, NumberSetting n, String name,
                                     boolean bare, int x, int y, int w, int mouseX, int mouseY,
                                     boolean hoverAllowed, Host host) {
        boolean editing = host.isEditing(n);
        boolean overValue = hoverAllowed && overNumberValue(font, mouseX, mouseY, n, bare, x, y, w);
        int highlight = editing || overValue ? GuiTheme.accentText() : GuiTheme.text();
        int valueY = GuiTheme.textY(y, VALUE_BAND);
        int right = x + w - PAD;
        int valueX;
        int underlineX;
        if (editing) {
            int room = Math.max(12, roomAfter(font, name, w));
            // A number being typed grows to the left. The caret stays put.
            int shown = Math.min(room, font.width(host.getEditField().get()));
            valueX = right - shown;
            host.getEditField().render(context, font, valueX, valueY, shown, highlight, true);
            // An empty box still needs a mark to aim at.
            underlineX = Math.min(valueX, right - 6);
        } else {
            String value = numberText(n, bare);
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

    // The value and a mark that the row opens. An open row lists every choice below its value.
    private static void renderChoice(GuiGraphicsExtractor context, Font font, EnumSetting<?> choice, String beside,
                                     int x, int y, int w, int ty, int mouseX, int mouseY,
                                     boolean hoverAllowed, Host host) {
        boolean open = host.isOpen(choice);
        int markX = x + w - PAD - RenderUtil.CHEVRON_WIDTH;
        RenderUtil.chevron(context, markX, y + (GuiTheme.SETTING_HEIGHT - RenderUtil.CHEVRON_HEIGHT) / 2, !open,
            GuiTheme.textFaint());
        int valueRight = markX - 4;
        List<String> value = valueLines(font, choice, beside, w);
        for (int i = 0; i < value.size(); i++) {
            String line = trimEnd(font, value.get(i), valueRight - x - PAD);
            context.text(font, line, valueRight - font.width(line), ty + i * NAME_PITCH, GuiTheme.accentText(), false);
        }
        if (!open) {
            return;
        }
        Stack options = options(font, choice, w);
        int listTop = optionsTop(font, choice, beside, y, w);
        for (int i = 0; i < choice.count(); i++) {
            int top = listTop + options.top(i);
            boolean over = hoverAllowed && isOver(mouseX, mouseY, x, top, w, options.height(i));
            boolean chosen = choice.isChosen(i);
            if (over) {
                context.fill(x, top, x + w, top + options.height(i), GuiTheme.HOVER_WASH);
                context.guiRenderState.up();
            }
            int dotX = x + PAD + OPTION_INSET;
            int dotY = top + (OPTION_HEIGHT - OPTION_DOT) / 2;
            context.fill(dotX, dotY, dotX + OPTION_DOT, dotY + OPTION_DOT,
                chosen ? GuiTheme.accent() : GuiTheme.scrollThumb());
            int labelX = dotX + OPTION_DOT + OPTION_GAP;
            int colour = chosen ? GuiTheme.accentText() : over ? GuiTheme.text() : GuiTheme.textDim();
            List<String> lines = options.lines().get(i);
            for (int line = 0; line < lines.size(); line++) {
                context.text(font, trimEnd(font, lines.get(line), x + w - PAD - labelX), labelX,
                    GuiTheme.textY(top, OPTION_HEIGHT) + line * NAME_PITCH, colour, false);
            }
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

    private static void renderText(GuiGraphicsExtractor context, Font font, TextSetting t, String label,
                                   int x, int w, int ty, Host host) {
        boolean editing = host.isEditing(t);
        int room = roomAfter(font, label, w);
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

    public static int blockHeight(SettingBlock block, int rowW, Host host) {
        return host.heightOf(block, rowW);
    }

    // Worked out afresh. The host asks once and keeps the answer.
    static int measure(SettingBlock block, int rowW, Host host) {
        return rows(ClientFonts.gui(), block, blockContentWidth(rowW), host).height()
            + (ResetFoot.shows(block) ? GuiTheme.SETTING_HEIGHT : 0);
    }

    // How every row of a block is set. A row that is not shown has no name and no height.
    private record Rows(Layout layout, Name[] names, int[] heights, int height) {
    }

    private static Rows rows(Font font, SettingBlock block, int cw, Host host) {
        Layout layout = layout(block);
        Name[] names = new Name[block.rows()];
        int[] heights = new int[block.rows()];
        int height = 4;
        for (int i = 0; i < block.rows(); i++) {
            if (layout.shown[i]) {
                Setting<?> setting = block.row(i);
                int w = layout.width(i, cw);
                names[i] = nameOf(font, setting, block.holdable(setting), w, host);
                heights[i] = names[i].lift() + lineHeight(font, setting, names[i], w, host);
                height += heights[i];
            }
        }
        return new Rows(layout, names, heights, height);
    }

    // A row is shown whilst it is visible and no setting above it in its family is folded. A
    // module's bind comes last and always shows.
    private record Layout(int[] indent, boolean[] shown, boolean[] parent) {

        // What a row keeps of the block once it has stepped in and left room for its fold mark.
        private int width(int row, int cw) {
            return cw - indent[row] - (parent[row] ? FOLD_ZONE : 0);
        }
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
        Rows rows = rows(font, block, cw, host);
        Layout layout = rows.layout();
        ResetMarks.Strip strip = new ResetMarks.Strip(block, layout.shown, rowX, cx + cw);
        int x = rowX + INDENT;
        int right = rowX + rowW - 2;
        int bottom = rowY + rows.height() + (strip.hasFoot() ? GuiTheme.SETTING_HEIGHT : 0) - 2;
        RenderUtil.roundedRect(context, x, rowY, right, bottom, GuiTheme.corner(),
            GuiTheme.bgSetting(), false, true);
        context.fill(x, rowY, x + 1, bottom, GuiTheme.accentOn(GuiTheme.bgSetting(), 0.55f));
        context.guiRenderState.up();

        int y = rowY + 2;
        for (int i = 0; i < block.rows(); i++) {
            if (!layout.shown[i]) {
                continue;
            }
            Setting<?> setting = block.row(i);
            int h = rows.heights()[i];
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
            render(context, font, setting, rows.names()[i], block.holdable(setting), sx, y, sw, mouseX, mouseY,
                hoverAllowed, host);
            strip.mark(context, i, y, h, textTop(setting, y), mouseX, mouseY, hoverAllowed, host);
            y += h;
        }
        if (strip.hasFoot()) {
            ResetFoot.render(context, font, strip, y, cx, cw, mouseX, mouseY, hoverAllowed, host);
        }
    }

    public static boolean clickBlock(SettingBlock block, double mx, double my, int rowX, int rowY,
                                     int rowW, int button, Host host, Drag drag) {
        boolean taken = press(block, mx, my, rowX, rowY, rowW, button, host, drag);
        if (taken) {
            host.forgetHeights();
        }
        return taken;
    }

    // A middle press waits whilst a drag holds a value because the drag would write over the reset
    // on the next frame.
    private static boolean press(SettingBlock block, double mx, double my, int rowX, int rowY,
                                 int rowW, int button, Host host, Drag drag) {
        int cx = blockContentX(rowX);
        int cw = blockContentWidth(rowW);
        int y = rowY + 2;
        Rows rows = rows(ClientFonts.gui(), block, cw, host);
        Layout layout = rows.layout();
        for (int i = 0; i < block.rows(); i++) {
            if (!layout.shown[i]) {
                continue;
            }
            Setting<?> setting = block.row(i);
            Name name = rows.names()[i];
            int h = rows.heights()[i];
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
                if (drag.history && setting.saves() && setting.hasDefault()
                    && !(setting instanceof TextSetting || setting instanceof KeybindSetting
                        || setting instanceof PickList<?> || setting instanceof ActionSetting)) {
                    drag.finish = Defaults.beginEdit(setting);
                }
                drag.indent = sx - cx;
                // A press on a line the name runs on to is a press on the name. A slider still
                // goes to where the press was.
                int line = y + name.lift();
                boolean onName = my < line;
                click(setting, block.holdable(setting), name,
                    onName && !(setting instanceof NumberSetting) ? sx + PAD : mx, Math.max(my, line), sx, line,
                    layout.width(i, cw), button, host, drag);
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

    // The name of a key in the lines of its chip. A key held with modifiers is broken after a
    // plus where the row is too narrow for the whole of it.
    private static List<String> keyLines(Font font, KeybindSetting bind, Host host, int w) {
        String label = host.isBinding(bind) ? BindCapture.LISTENING : bind.getValueString();
        int room = w - 2 * PAD - CHIP_PAD;
        List<String> lines = new ArrayList<>();
        int from = 0;
        while (font.width(label.substring(from)) > room) {
            int cut = -1;
            for (int next = label.indexOf(Bind.JOIN, from) + 1;
                 next > 0 && next < label.length() && font.width(label.substring(from, next)) <= room;
                 next = label.indexOf(Bind.JOIN, next) + 1) {
                cut = next;
            }
            if (cut < 0) {
                break;
            }
            lines.add(label.substring(from, cut));
            from = cut;
        }
        lines.add(trimEnd(font, label.substring(from), room));
        return lines;
    }

    private static String wayLabel(KeybindSetting bind) {
        return bind.isHold() ? HOLD_LABEL : SWITCH_LABEL;
    }

    private static int chipWidth(Font font, String label) {
        return font.width(label) + CHIP_PAD;
    }

    private static int chipWidth(Font font, List<String> lines) {
        int widest = 0;
        for (String line : lines) {
            widest = Math.max(widest, chipWidth(font, line));
        }
        return widest;
    }

    private static int wayChipRight(Font font, List<String> key, boolean stacked, int x, int w) {
        int right = x + w - PAD;
        return stacked ? right : right - chipWidth(font, key) - CHIP_GAP;
    }

    // The chip stands on the first line under the name whether the key shares that line or not.
    private static boolean overWayChip(Font font, KeybindSetting bind, boolean stacked, Host host,
                                       double mx, double my, int x, int y, int w) {
        int right = wayChipRight(font, keyLines(font, bind, host, w), stacked, x, w);
        return mx >= right - chipWidth(font, wayLabel(bind)) && mx < right
            && my >= y && my < y + GuiTheme.SETTING_HEIGHT;
    }

    private static void chip(GuiGraphicsExtractor context, Font font, int right, int y,
                             List<String> lines, boolean listening, boolean lit) {
        int line = GuiTheme.SETTING_HEIGHT - 4;
        int left = right - chipWidth(font, lines);
        int top = y + 2;
        RenderUtil.roundedRect(context, left, top, right, top + line + (lines.size() - 1) * NAME_PITCH, 2,
            listening ? GuiTheme.accentOn(GuiTheme.bgRow(), 0.5f) : lit ? GuiTheme.bgRowHover() : GuiTheme.bgRow());
        context.guiRenderState.up();
        int colour = listening ? GuiTheme.accentText() : lit ? GuiTheme.text() : GuiTheme.textDim();
        for (int i = 0; i < lines.size(); i++) {
            context.text(font, lines.get(i), left + CHIP_PAD / 2, GuiTheme.textY(top, line) + i * NAME_PITCH, colour,
                false);
        }
    }

    // The hit test has already been done by the caller. Each kind of row says whether the press
    // changed something worth saving.
    private static void click(Setting<?> setting, boolean holdable, Name name, double mx, double my,
                              int x, int y, int width, int button, Host host, Drag drag) {
        if (!InputUtil.isLeft(button) && !InputUtil.isRight(button)) {
            return;
        }
        boolean left = InputUtil.isLeft(button);
        boolean changed = switch (setting) {
            case KeybindSetting k -> clickBind(k, holdable, name.tight(), mx, my, x, y, width, host);
            case BoolSetting b -> {
                b.toggle();
                yield true;
            }
            case NumberSetting n -> clickNumber(n, left, name.tight(), mx, my, x, y, width, host, drag);
            case EnumSetting<?> e -> clickChoice(e, left, name.beside(), my, y, width, host);
            case ColorSetting c -> clickColor(c, left, mx, my, x, y, width, host, drag);
            case PickList<?> r -> {
                host.openPicker(r);
                yield true;
            }
            case TextSetting t -> {
                host.startEditing(t);
                yield false;
            }
            case RankSetting<?> r -> clickRank(r, left, my, y, width, drag);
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

    private static boolean clickBind(KeybindSetting bind, boolean holdable, boolean stacked, double mx,
                                     double my, int x, int y, int width, Host host) {
        if (holdable && overWayChip(ClientFonts.gui(), bind, stacked, host, mx, my, x, y, width)) {
            bind.setHold(!bind.isHold());
            return true;
        }
        host.startListening(bind);
        return false;
    }

    private static boolean clickNumber(NumberSetting number, boolean left, boolean bare, double mx, double my,
                                       int x, int y, int width, Host host, Drag drag) {
        if (left && overNumberValue(ClientFonts.gui(), mx, my, number, bare, x, y, width)) {
            host.startEditing(number);
            return false;
        }
        number.beginSlider();
        drag.slider = number;
        number.setFromSlider(fraction(x, width, mx));
        return true;
    }

    // A right press steps to the next choice without opening the list.
    private static boolean clickChoice(EnumSetting<?> choice, boolean left, String beside, double my, int y,
                                       int width, Host host) {
        Font font = ClientFonts.gui();
        int option = host.isOpen(choice)
            ? options(font, choice, width).at(my - optionsTop(font, choice, beside, y, width)) : -1;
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
    private static boolean clickRank(RankSetting<?> rank, boolean left, double my, int y, int width, Drag drag) {
        int index = Entries.of(ClientFonts.gui(), rank, width).stack().at(my - entriesTop(y));
        if (index < 0) {
            return false;
        }
        if (left) {
            drag.grab(rank, index, width, my, entriesTop(y));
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
