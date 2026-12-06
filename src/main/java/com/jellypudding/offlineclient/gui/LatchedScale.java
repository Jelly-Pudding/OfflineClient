package com.jellypudding.offlineclient.gui;

import com.jellypudding.offlineclient.OfflineClient;
import com.jellypudding.offlineclient.modules.misc.ClickGuiModule;
import com.jellypudding.offlineclient.util.Modules;
import com.mojang.blaze3d.platform.Window;

// Dragging the scale slider would otherwise move the slider out from under the pointer.
public final class LatchedScale {

    private float value = guiScale();
    private boolean held;

    // The client's screens keep their size whatever the game's own scale is. The size is a whole
    // number of screen pixels and never outgrows the largest scale the game would pick for the
    // window.
    public static float guiScale() {
        Window window = OfflineClient.MC.getWindow();
        int vanilla = window.getGuiScale();
        if (vanilla <= 0) {
            return 1;
        }
        int largest = Math.max(1, window.calculateScale(0, false));
        int wanted = Modules.get(ClickGuiModule.class).pixelSize(window.getHeight());
        return Math.clamp(wanted, 1, largest) / (float) vanilla;
    }

    // A new scale is only picked up whilst nothing is held.
    public void refresh() {
        if (!held) {
            value = guiScale();
        }
    }

    public float get() {
        return value;
    }

    public boolean isHeld() {
        return held;
    }

    public void hold(boolean held) {
        this.held = held;
    }

    public double toView(double screen) {
        return screen / value;
    }
}
