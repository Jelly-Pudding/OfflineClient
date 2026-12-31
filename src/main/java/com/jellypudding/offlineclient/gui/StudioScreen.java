package com.jellypudding.offlineclient.gui;

import com.google.gson.JsonObject;
import com.jellypudding.offlineclient.OfflineClient;
import com.jellypudding.offlineclient.config.LocalPreferences;
import com.jellypudding.offlineclient.gui.SettingCatalog.Filter;
import com.jellypudding.offlineclient.gui.SettingCatalog.Row;
import com.jellypudding.offlineclient.modules.misc.ClickGuiModule;
import com.jellypudding.offlineclient.render.ClientFonts;
import com.jellypudding.offlineclient.setting.Defaults;
import com.jellypudding.offlineclient.setting.KeybindSetting;
import com.jellypudding.offlineclient.setting.NumberSetting;
import com.jellypudding.offlineclient.setting.Setting;
import com.jellypudding.offlineclient.util.InputUtil;
import com.jellypudding.offlineclient.util.KeyUse;
import com.jellypudding.offlineclient.util.Modules;
import com.jellypudding.offlineclient.util.RenderUtil;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.KeyEvent;

import java.util.List;

public final class StudioScreen extends GuiScreenBase {
    private static final int TOP = 47;
    private static final int PRESETS = 3;
    private SettingCatalog catalog;
    private boolean expanded = LocalPreferences.get().flag("view", "allFields");
    private final ScrollBar results = new ScrollBar();
    private final ScrollBar editor = new ScrollBar();
    private final SettingWidget.Drag drag = new SettingWidget.Drag(true);
    private final HoverTip tip = new HoverTip();
    private Filter filter = Filter.ALL;
    private List<Row> matches;
    private Row selected;
    private SettingBlock block;
    private boolean confirm;
    private boolean replace;
    private ProfilePreview preview;
    private ProfileLayers layers;
    private JsonObject inherited;
    private String previewTitle;
    private int slot;
    private int previewOffset;
    private int previewRows;
    private String note = "";
    private int left;
    private int right;
    private int divider;
    private int height;
    private int rowHeight = GuiTheme.ROW_HEIGHT;
    private int detailHeight;
    private int editWidth;

    @Override
    protected void init() {
        super.init();
        layers = ProfileLayers.current();
        // A HUD element may have been added or removed in a child editor.
        catalog = new SettingCatalog(OfflineClient.INSTANCE.getModuleManager().getAll());
        if (matches == null) {
            refresh();
        } else {
            reconcile();
        }
    }

    private List<Row> visibleRows() {
        return !expanded && filter == Filter.ALL && !isSearching() ? catalog.modules() : catalog.find(filter, search());
    }

    private void reconcile() {
        int index = selected == null ? -1 : matches.indexOf(selected);
        matches = visibleRows();
        if (selected != null) {
            for (Row row : matches) {
                if (row.key().equals(selected.key())) {
                    bind(row);
                    return;
                }
            }
        }
        select(matches.isEmpty() ? null : matches.get(Math.clamp(index, 0, matches.size() - 1)));
    }

    private void refresh() {
        matches = visibleRows();
        results.setOffset(0);
        select(matches.isEmpty() ? null : matches.getFirst());
    }

    private void bind(Row row) {
        selected = row;
        block = row == null ? null : row.block();
        inherited = row == null ? new JsonObject() : layers.inherited(row);
    }

    private void select(Row row) {
        bind(row);
        preview = null;
        replace = false;
        confirm = false;
        note = "";
        ResetFoot.disarm();
        releaseDrags();
        editor.setOffset(0);
        settings.forgetHeights();
        if (row != null && row.setting() instanceof KeybindSetting key && key.isBound()) {
            List<String> conflicts = KeyUse.others(key.getValue(), key);
            if (!conflicts.isEmpty()) {
                note = "Key also used by " + String.join(", ", conflicts);
            }
        }
    }

    private String presetKey() {
        return selected.module().getName() + "/" + slot;
    }

    private void savePreset() {
        LocalPreferences prefs = LocalPreferences.get();
        if (!replace && prefs.preset(presetKey()) != null) {
            replace = true;
            note = "Replace this module preset? Click again to confirm.";
            return;
        }
        replace = false;
        var data = ProfilePreview.snapshot(selected.module());
        if (data.isEmpty()) {
            note = "This module has no shareable settings.";
        } else if (prefs.update("presets", values -> values.add(presetKey(), data))) {
            note = "Saved " + data.size() + " settings. Binds, text and module switches stay separate.";
        } else {
            note = "Preset could not be saved";
        }
    }

    private void previewPreset() {
        var data = LocalPreferences.get().preset(presetKey());
        if (data == null) {
            note = "Empty slot. Save a module preset first.";
            return;
        }
        preview("Preset " + (slot + 1), data);
    }

    private void preview(String title, JsonObject data) {
        previewTitle = title;
        try {
            preview = new ProfilePreview(selected.module(), data);
        } catch (RuntimeException failure) {
            note = "Invalid settings. Nothing changed.";
            return;
        }
        previewOffset = 0;
        if (preview.lines().isEmpty()) {
            preview = null;
            note = "No differences";
        }
    }

    private void drawPreview(GuiGraphicsExtractor g, Font f, int mx, int my) {
        int y = TOP + height + 17;
        g.text(f, selected.module().getName() + " / " + previewTitle + " / "
            + preview.lines().size() + " changes", left, TOP + 4, GuiTheme.accentText(), false);
        previewRows = Math.max(1, (height - 21) / rowHeight);
        for (int i = 0; i < previewRows && i + previewOffset < preview.lines().size(); i++) {
            String line = preview.lines().get(i + previewOffset);
            g.text(f, SettingWidget.trimEnd(f, line, right - left), left, TOP + 23 + i * rowHeight, GuiTheme.text(), false);
        }
        button(g, f, left, y, 68, "Cancel", mx, my, true);
        button(g, f, right - 68, y, 68, "Apply", mx, my, true);
    }

    private boolean clickPreview(double mx, double my, int button) {
        int y = TOP + height + 17;
        if (InputUtil.isLeft(button) && SettingWidget.isOver(mx, my, left, y, 68, 15)) {
            preview = null;
        } else if (InputUtil.isLeft(button) && SettingWidget.isOver(mx, my, right - 68, y, 68, 15)) {
            try {
                Defaults.Change change = preview.apply();
                note = change == null ? "No changes" : "Restored " + change.size() + " settings. Undo to revert.";
            } catch (RuntimeException failure) {
                note = "Invalid preset. Previous values restored.";
            }
            preview = null;
        }
        return true;
    }

    private void pin() {
        if (!LocalPreferences.get().toggle("pins", selected.key())) {
            note = "Could not save pin";
        } else if (filter == Filter.PINNED) {
            reconcile();
        }
    }

    private List<Setting<?>> resetScope() {
        return selected.family().stream().filter(s -> !(s instanceof KeybindSetting) && s.isChanged()).toList();
    }

    private void reset() {
        List<Setting<?>> scope = resetScope();
        if (scope.isEmpty()) {
            note = "No changed settings in this group";
        } else if (!confirm) {
            confirm = true;
            note = "Reset " + scope.size() + " changed settings? Binds and enabled state stay.";
        } else {
            Defaults.reset(selected.title(), scope);
            confirm = false;
            note = "Reset " + scope.size() + " settings";
        }
    }

    @Override
    protected void renderGui(GuiGraphicsExtractor g, int mx, int my, float partialTicks) {
        Font font = ClientFonts.gui();
        rowHeight = GuiTheme.rowHeight();
        int width = Math.min(600, viewWidth() - 16);
        left = (viewWidth() - width) / 2;
        right = left + width;
        divider = left + Math.min(200, width * 2 / 5);
        height = Math.max(30, viewHeight() - TOP - 42);
        editWidth = right - divider - GuiTheme.SCROLL_GUTTER;
        tip.clear();
        RenderUtil.roundedRect(g, left - 4, 4, right + 4, TOP + height + 37, GuiTheme.corner() + 2, GuiTheme.bgSolid());
        g.guiRenderState.up();
        button(g, font, left, 8, 38, "Back", mx, my, true);
        g.text(font, "Studio", left + 45, 11, GuiTheme.accentText(), false);
        if (preview != null) {
            drawPreview(g, font, mx, my);
            return;
        }
        if (filter == Filter.ALL && !isSearching()) {
            button(g, font, right - 184, 8, 57, expanded ? "Compact" : "Expand", mx, my, true);
        }
        if (width >= 354) {
            button(g, font, right - 261, 8, 74, "Copy theme", mx, my, true);
        }
        button(g, font, right - 64, 8, 64, "Accounts", mx, my, true);
        button(g, font, right - 124, 8, 57, "Themes", mx, my, true);
        renderSearchBox(g, font, left, 27, width - 150, mx, my, matches.size());
        for (Filter mode : Filter.values()) {
            int x = right - 147 + mode.ordinal() * 49;
            String label = switch (mode) {
                case ALL -> "All";
                case CHANGED -> "Changed";
                case PINNED -> "Pinned";
            };
            button(g, font, x, 27, 47, label, mx, my, mode == filter);
        }
        drawResults(g, font, mx, my);
        if (selected != null) {
            drawEditor(g, font, mx, my);
        } else {
            g.text(font, filter == Filter.PINNED ? "Pin a row in All first" : "No matches",
                divider + 6, TOP + 5, GuiTheme.textDim(), false);
        }
        button(g, font, left + 71, TOP + height + 17, 48, "Undo", mx, my, true);
        tip.render(g, font, mx, my, viewWidth(), viewHeight());
    }

    private void drawResults(GuiGraphicsExtractor g, Font font, int mx, int my) {
        int w = divider - left - 3;
        int total = matches.size() * rowHeight;
        int rowWidth = ScrollBar.rowWidth(w, total, height);
        results.update(my, total, height);
        g.enableScissor(left, TOP, left + rowWidth, TOP + height);
        int first = results.getOffset() / rowHeight;
        for (int i = first; i < Math.min(matches.size(), first + height / rowHeight + 2); i++) {
            Row row = matches.get(i);
            int y = TOP + i * rowHeight - results.getOffset();
            boolean over = SettingWidget.isOver(mx, my, left, y, rowWidth, rowHeight);
            int color = row == selected ? GuiTheme.accentOn(GuiTheme.bgRow(), 0.38f)
                : over ? GuiTheme.bgRowHover() : GuiTheme.bgRow();
            g.fill(left, y, left + rowWidth, y + rowHeight - 1, color);
            g.guiRenderState.up();
            boolean module = row.setting() == null;
            int x = left + (module ? 4 : 10);
            String label = (row.pinned() ? "* " : "") + row.title();
            if (!module && (isSearching() || filter != Filter.ALL)) {
                label = row.module().getName() + " / " + label;
            }
            g.text(font, SettingWidget.trimEnd(font, label, rowWidth - 14), x, y + 4,
                module ? GuiTheme.accentText() : row.changed() ? GuiTheme.text() : GuiTheme.textDim(), false);
            if (over && my >= TOP && my < TOP + height && font.width(label) > rowWidth - 14) {
                tip.say(label);
            }
        }
        g.disableScissor();
        results.render(g, left, w, TOP, height, total, mx, my);
    }

    private void drawEditor(GuiGraphicsExtractor g, Font font, int mx, int my) {
        int w = right - divider;
        String title = selected.module().getName();
        if (selected.setting() == null) {
            title += "   /   " + selected.module().getCategory().getDisplayName();
            if (selected.module().isTogglable()) {
                title += selected.module().isEnabled() ? "   /   On" : "   /   Off";
            }
        }
        if (selected.setting() != null) {
            title += " / " + selected.title();
        }
        g.text(font, SettingWidget.trimEnd(font, title, w - 46), divider + 4, TOP + 4, GuiTheme.accentText(), false);
        button(g, font, right - 40, TOP, 40, selected.pinned() ? "Unpin" : "Pin", mx, my, true);
        int top = TOP + 19;
        int view = height - 38;
        int presetY = TOP + height - 16;
        int third = w / 3;
        button(g, font, divider, presetY, third - 2, "Slot " + (slot + 1), mx, my, true);
        button(g, font, divider + third, presetY, third - 2, replace ? "Replace?" : "Save", mx, my, true);
        button(g, font, divider + 2 * third, presetY, third - 2, "Preview", mx, my, true);
        detailHeight = SettingWidget.blockHeight(block, editWidth, settings);
        editor.update(my, detailHeight, view);
        editor.scroll(0, detailHeight, view);
        drag.follow(SettingWidget.blockContentX(divider), SettingWidget.blockContentWidth(editWidth), mx, my);
        g.enableScissor(divider, top, divider + editWidth, top + view);
        SettingWidget.renderBlock(g, block, divider, top - editor.getOffset(), editWidth, mx, my,
            SettingWidget.isOver(mx, my, divider, top, editWidth, view), settings);
        g.disableScissor();
        editor.render(g, divider, w, top, view, detailHeight, mx, my);
        int bottom = TOP + height + 3;
        String source = layers.source(selected, inherited);
        String info = note.isEmpty() ? (source.isEmpty() ? "" : source + "   /   ") + selected.help() : note;
        if (!inherited.isEmpty() && right - left >= 350) {
            button(g, font, right - 148, bottom + 14, 65, "Inherit", mx, my, true);
        }
        g.text(font, SettingWidget.trimEnd(font, info, right - left - 6), left + 2, bottom + 2,
            GuiTheme.textDim(), false);
        button(g, font, left, bottom + 14, 68, confirm ? "Confirm" : "Reset group", mx, my, true);
        button(g, font, right - 80, bottom + 14, 80, "Full module", mx, my, true);
        if (selected.setting() instanceof NumberSetting && right - left >= 305) {
            button(g, font, left + 122, bottom + 14, 36, "- step", mx, my, true);
            button(g, font, left + 161, bottom + 14, 36, "+ step", mx, my, true);
        }
    }

    private static void button(GuiGraphicsExtractor g, Font f, int x, int y, int w, String label, int mx, int my,
                               boolean lit) {
        GuiTheme.button(g, f, x, y, w, 15, label, SettingWidget.isOver(mx, my, x, y, w, 15), lit);
    }

    private void step(int direction) {
        if (selected != null && selected.setting() instanceof NumberSetting n && n.isVisible()) {
            Defaults.record(selected.title(), n, () -> n.setValue(n.getValue() + direction * n.getStep()));
        }
    }

    private void undo() {
        Defaults.Undone undone = Defaults.undoNewest();
        note = undone == null ? "Nothing to undo" : "Undid " + undone.name();
    }

    private void fullModule() {
        Row target = selected;
        filter = Filter.ALL;
        searchBar.clear();
        refresh();
        for (int i = 0; i < matches.size(); i++) {
            Row row = matches.get(i);
            if (row.module() == target.module() && row.setting() == null) {
                select(row);
                results.setOffset(ScrollBar.clamp(i * rowHeight, matches.size() * rowHeight, height));
                return;
            }
        }
    }

    @Override
    protected boolean clickGui(double mx, double my, int button) {
        if (preview != null) {
            if (SettingWidget.isOver(mx, my, left, 8, 38, 15)) {
                preview = null;
                return true;
            }
            return clickPreview(mx, my, button);
        }
        if (settings.takeClick(button)) {
            return true;
        }
        settings.beginClick();
        if (clickSearchBox(mx, my) != SearchField.Click.MISSED) {
            return true;
        }
        int y = TOP + height + 17;
        boolean resetButton = selected != null && SettingWidget.isOver(mx, my, left, y, 68, 15);
        int presetY = TOP + height - 16;
        int third = (right - divider) / 3;
        boolean saveButton = SettingWidget.isOver(mx, my, divider + third, presetY, third - 2, 15);
        if (!saveButton) {
            replace = false;
        }
        if (!resetButton) {
            confirm = false;
            note = "";
        }
        if (InputUtil.isLeft(button)) {
            if (SettingWidget.isOver(mx, my, left, 8, 38, 15)) {
                onClose();
                return true;
            }
            if (filter == Filter.ALL && !isSearching() && SettingWidget.isOver(mx, my, right - 184, 8, 57, 15)) {
                expanded = !expanded;
                LocalPreferences.get().put("view", "allFields", expanded ? "true" : null);
                if (selected == null) {
                    refresh();
                } else {
                    fullModule();
                }
                return true;
            }
            if (SettingWidget.isOver(mx, my, left + 71, y, 48, 15)) {
                undo();
                return true;
            }
            if (SettingWidget.isOver(mx, my, right - 64, 8, 64, 15)) {
                OfflineClient.MC.gui.setScreen(new AccountsScreen(this));
                return true;
            }
            if (right - left >= 354 && SettingWidget.isOver(mx, my, right - 261, 8, 74, 15)) {
                ClickGuiModule gui = Modules.get(ClickGuiModule.class);
                OfflineClient.MC.keyboardHandler.setClipboard(SettingsCopy.text(gui.getName(), gui.appearance()));
                note = "Theme copied. Paste on ClickGUI to restore the appearance.";
                return true;
            }
            if (SettingWidget.isOver(mx, my, right - 124, 8, 57, 15)) {
                note = "Theme " + Modules.get(ClickGuiModule.class).cyclePalette() + "   /   Undo to restore";
                return true;
            }
            for (Filter mode : Filter.values()) {
                if (SettingWidget.isOver(mx, my, right - 147 + mode.ordinal() * 49, 27, 47, 15)) {
                    filter = mode;
                    refresh();
                    return true;
                }
            }
            if (results.press(mx, my, left, divider - left - 3, TOP, height, matches.size() * rowHeight)) {
                return true;
            }
            if (selected != null) {
                if (SettingWidget.isOver(mx, my, right - 40, TOP, 40, 15)) {
                    pin();
                    return true;
                }
                if (resetButton) {
                    reset();
                    return true;
                }
                if (!inherited.isEmpty() && right - left >= 350
                    && SettingWidget.isOver(mx, my, right - 148, y, 65, 15)) {
                    preview("Linked settings", inherited);
                    return true;
                }
                if (SettingWidget.isOver(mx, my, right - 80, y, 80, 15)) {
                    fullModule();
                    return true;
                }
                if (selected.setting() instanceof NumberSetting && right - left >= 305
                    && SettingWidget.isOver(mx, my, left + 122, y, 75, 15)) {
                    step(mx < left + 160 ? -1 : 1);
                    return true;
                }
                if (SettingWidget.isOver(mx, my, divider, presetY, third - 2, 15)) {
                    slot = (slot + 1) % PRESETS;
                    note = LocalPreferences.get().preset(presetKey()) == null ? "Empty slot" : "Saved module preset";
                    return true;
                }
                if (saveButton) {
                    savePreset();
                    return true;
                }
                if (SettingWidget.isOver(mx, my, divider + 2 * third, presetY, third - 2, 15)) {
                    previewPreset();
                    return true;
                }
                if (editor.press(mx, my, divider, right - divider, TOP + 19, height - 38, detailHeight)) {
                    return true;
                }
            }
        }
        if (SettingWidget.isOver(mx, my, left, TOP, divider - left - 3, height)) {
            int i = (int) (my - TOP + results.getOffset()) / rowHeight;
            if (i < matches.size()) {
                select(matches.get(i));
                if (InputUtil.isRight(button)) {
                    pin();
                }
            }
            return true;
        }
        return selected != null && SettingWidget.isOver(mx, my, divider, TOP + 19, editWidth, height - 38)
            && SettingWidget.clickBlock(block, mx, my, divider, TOP + 19 - editor.getOffset(),
                editWidth, button, settings, drag);
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (preview != null) {
            if (event.key() == InputConstants.KEY_ESCAPE) {
                preview = null;
            }
            return true;
        }
        if (!isTyping()) {
            if (InputUtil.isUndo(event)) {
                undo();
                if (filter == Filter.CHANGED) {
                    reconcile();
                }
                return true;
            }
            switch (event.key()) {
                case InputConstants.KEY_UP, InputConstants.KEY_DOWN -> {
                    if (!matches.isEmpty()) {
                        int move = event.key() == InputConstants.KEY_UP ? -1 : 1;
                        int i = Math.clamp(matches.indexOf(selected) + move, 0, matches.size() - 1);
                        select(matches.get(i));
                        results.setOffset(Math.clamp(results.getOffset(), (i + 1) * rowHeight - height, i * rowHeight));
                    }
                    return true;
                }
                case InputConstants.KEY_LEFT, InputConstants.KEY_RIGHT -> {
                    step(event.key() == InputConstants.KEY_LEFT ? -1 : 1);
                    if (filter == Filter.CHANGED) {
                        reconcile();
                    }
                    return true;
                }
                case InputConstants.KEY_TAB -> {
                    searchBar.setFocused(true);
                    return true;
                }
            }
        }
        return super.keyPressed(event);
    }

    @Override
    protected boolean scrollGui(double mx, double my, double amount) {
        if (preview != null) {
            previewOffset = Math.clamp(previewOffset - (int) Math.signum(amount) * 3,
                0, Math.max(0, preview.lines().size() - previewRows));
        } else if (mx < divider) {
            results.scroll(ScrollBar.wheelDelta(amount), matches.size() * rowHeight, height);
        } else {
            editor.scroll(ScrollBar.wheelDelta(amount), detailHeight, height - 38);
        }
        return true;
    }

    @Override
    protected void onSearchChanged() {
        refresh();
    }

    @Override
    protected void releaseDrags() {
        results.release();
        editor.release();
        drag.release();
    }

    @Override
    protected boolean releaseGui(double mx, double my, int button) {
        releaseDrags();
        if (preview == null && !isTyping()) {
            if (selected != null && catalog.stale(selected.module())) {
                catalog = new SettingCatalog(OfflineClient.INSTANCE.getModuleManager().getAll());
                reconcile();
            } else if (filter == Filter.CHANGED) {
                reconcile();
            }
        }
        return true;
    }

    @Override
    protected boolean isWindowStyle() {
        return Modules.get(ClickGuiModule.class).isWindow();
    }

    @Override
    protected void setTooltip(String text) {
        tip.say(text);
    }

    @Override
    protected void saveState() {
        OfflineClient.INSTANCE.getConfigManager().saveSoon();
    }

    @Override
    public void onClose() {
        settings.beginClick();
        releaseDrags();
        saveState();
        OfflineClient.MC.gui.setScreen(isWindowStyle() ? new WindowGuiScreen() : new ClickGuiScreen());
    }
}
