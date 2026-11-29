package com.jellypudding.offlineclient.modules.render;

import com.jellypudding.offlineclient.event.Subscribe;
import com.jellypudding.offlineclient.event.events.MouseScrollEvent;
import com.jellypudding.offlineclient.event.events.TickEvent;
import com.jellypudding.offlineclient.module.Category;
import com.jellypudding.offlineclient.module.Module;
import com.jellypudding.offlineclient.setting.BoolSetting;
import com.jellypudding.offlineclient.setting.KeybindSetting;
import com.jellypudding.offlineclient.setting.NumberSetting;
import com.jellypudding.offlineclient.util.AwayView;
import com.jellypudding.offlineclient.util.InventoryUtil;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.CameraType;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;

import java.util.Locale;

// CameraMixin reads the distance and the wall setting from the third person distance hook.
public final class CameraTweaks extends Module {

    private static final double NOTCH_SHARE = 0.25;
    private static final double MIN_DISTANCE = 0.5;

    private final BoolSetting customDistance = new BoolSetting("Custom distance",
        "Uses your own third person distance instead of the vanilla four blocks.", true);
    private final NumberSetting distance = new NumberSetting("Distance",
        "How far behind you the third person camera sits.", 10, 1, 64, 0.5, " blocks")
        .under(customDistance);
    private final BoolSetting scrolling = new BoolSetting("Scrolling",
        "The mouse wheel moves the camera in and out whilst in third person.", true)
        .under(customDistance);
    private final KeybindSetting scrollKey = new KeybindSetting("Scroll key",
        "A key that must be held for the wheel to move the camera. Unbound means always.", InputConstants.KEY_LALT)
        .under(scrolling);
    private final NumberSetting sensitivity = new NumberSetting("Sensitivity",
        "How much of the distance one wheel notch adds or takes away.", 1, 0.1, 3, 0.1, "x").min(0.01)
        .under(scrolling);
    private final BoolSetting noClip = new BoolSetting("No clip",
        "Lets the camera pass through walls instead of snapping back to your head.", true);
    private final BoolSetting inContainers = new BoolSetting("Third person in containers",
        "Shows you from behind whilst a chest or another container is open. You see what goes on around you.",
        false);
    private final BoolSetting inInventory = new BoolSetting("In your inventory too",
        "Does the same whilst your own inventory is open.", false)
        .under(inContainers);

    private double scrolled;
    private double lastSetting;
    private CameraType lastView;
    // True whilst an open container holds the camera behind a player who looked out of their
    // own eyes.
    private boolean steppedBack;

    public CameraTweaks() {
        super("CameraTweaks", "Pulls the third person camera further out and through walls.", Category.RENDER);
        addSettings(customDistance, distance, scrolling, scrollKey, sensitivity, noClip, inContainers, inInventory);
        searchTags("camera distance", "camera no clip", "third person", "perspective", "auto f5");
    }

    @Override
    public String getSuffix() {
        if (!customDistance.isOn()) {
            return null;
        }
        return String.format(Locale.ROOT, "%.1f", current());
    }

    @Override
    protected void onEnable() {
        reset();
        lastView = mc.options.getCameraType();
    }

    @Override
    protected void onDisable() {
        stepForward();
    }

    private void reset() {
        scrolled = distance.getValue();
        lastSetting = scrolled;
    }

    @Subscribe
    private void onTick(TickEvent event) {
        followContainers();
        CameraType view = mc.options.getCameraType();
        if (view != lastView || distance.getValue() != lastSetting) {
            lastView = view;
            reset();
        }
    }

    @Subscribe
    private void onScroll(MouseScrollEvent event) {
        if (!customDistance.isOn() || !scrolling.isOn() || mc.gui.screen() != null
            || mc.options.getCameraType() == CameraType.FIRST_PERSON) {
            return;
        }
        if (scrollKey.isBound() && !scrollKey.isHeld()) {
            return;
        }
        double before = current();
        scrolled = Math.max(MIN_DISTANCE, before - event.getAmount() * NOTCH_SHARE * sensitivity.getValue() * before);
        event.cancel();
    }

    // A camera that is away from the player already shows them.
    private void followContainers() {
        boolean open = inContainers.isOn() && AwayView.active() == null && (InventoryUtil.containerOpen()
            || inInventory.isOn() && mc.gui.screen() instanceof AbstractContainerScreen);
        if (!open) {
            stepForward();
        } else if (mc.options.getCameraType().isFirstPerson()) {
            steppedBack = true;
            mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
        }
    }

    private void stepForward() {
        if (steppedBack) {
            steppedBack = false;
            mc.options.setCameraType(CameraType.FIRST_PERSON);
        }
    }

    private double current() {
        if (scrolled <= 0) {
            reset();
        }
        return scrolled;
    }

    // Vanilla passes in the distance it wants before the wall check shortens it.
    public float adjustDistance(float vanilla) {
        if (!isEnabled() || !customDistance.isOn()) {
            return vanilla;
        }
        return (float) current();
    }

    public boolean passesThroughWalls() {
        return isEnabled() && noClip.isOn();
    }
}
