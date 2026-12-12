package com.jellypudding.offlineclient.gui;

import com.jellypudding.offlineclient.module.Module;
import net.minecraft.client.gui.GuiGraphicsExtractor;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

public final class Panel extends PanelFrame {

    private final List<ModuleRow> rows = new ArrayList<>();
    private final SettingWidget.Host host;

    public Panel(String title, List<Module> modules, SettingWidget.Host host, int x, int y) {
        super(title, x, y, GuiTheme.PANEL_WIDTH, 0);
        this.host = host;
        refresh(modules);
    }

    // A row that was open stays open.
    public void refresh(List<Module> modules) {
        List<String> open = openModules();
        rows.clear();
        for (Module module : modules) {
            rows.add(new ModuleRow(module, host));
        }
        open(open);
    }

    public boolean isEmpty() {
        return rows.isEmpty();
    }

    public List<String> openModules() {
        List<String> open = new ArrayList<>();
        for (ModuleRow row : rows) {
            if (row.isExpanded()) {
                open.add(row.getModule().getName());
            }
        }
        return open;
    }

    public void open(Collection<String> names) {
        for (ModuleRow row : rows) {
            if (names.contains(row.getModule().getName())) {
                row.setExpanded(true);
            }
        }
    }

    @Override
    protected int contentHeight() {
        return ModuleRow.totalHeight(rows, getWidth());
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

    @Override
    protected void releaseContent() {
        for (ModuleRow row : rows) {
            row.mouseReleased();
        }
    }

    @Override
    protected void cancelContent() {
        for (ModuleRow row : rows) {
            row.cancelDrag();
        }
    }
}
