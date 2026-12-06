package com.jellypudding.offlineclient.gui;

import com.jellypudding.offlineclient.module.Module;
import net.minecraft.client.gui.GuiGraphicsExtractor;

import java.util.ArrayList;
import java.util.List;

public final class Panel extends PanelFrame {

    private final List<ModuleRow> rows = new ArrayList<>();
    private final SettingWidget.Host host;
    private final SettingsCard card;

    public Panel(String title, List<Module> modules, SettingWidget.Host host, SettingsCard card, int x, int y) {
        super(title, x, y, GuiTheme.PANEL_WIDTH, 0);
        this.host = host;
        this.card = card;
        refresh(modules);
    }

    public void refresh(List<Module> modules) {
        rows.clear();
        for (Module module : modules) {
            rows.add(new ModuleRow(module, host, card));
        }
    }

    public boolean isEmpty() {
        return rows.isEmpty();
    }

    @Override
    protected int contentHeight() {
        return ModuleRow.totalHeight(rows);
    }

    @Override
    protected void renderContent(GuiGraphicsExtractor context, int viewTop, int view, int mouseX, int mouseY) {
        ModuleRow.renderAll(context, rows, getX(), viewTop, view, getWidth(), getScrollOffset(), mouseX, mouseY);
    }

    @Override
    protected boolean clickContent(double mx, double my, int button, int viewTop, int view) {
        for (ModuleRow row : rows) {
            if (row.mouseClicked(mx, my, button)) {
                return true;
            }
        }
        return false;
    }
}
