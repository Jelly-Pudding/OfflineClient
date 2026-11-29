package com.jellypudding.offlineclient.rig.core;

import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.state.gui.ColoredRectangleRenderState;
import net.minecraft.client.renderer.state.gui.GuiElementRenderState;
import net.minecraft.client.renderer.state.gui.GuiTextRenderState;
import net.minecraft.world.entity.EntityType;

import java.util.ArrayList;
import java.util.List;

// Collects what one frame of the interface draws and which entities its world shows. Mixins of
// the rig feed it from the game's own lists of things to draw and it stops by itself when the
// frame ends.
public final class FrameTap {

    // An entity in the world of a frame with the words of its name tag. Empty for no tag.
    public record Seen(EntityType<?> kind, String tag) {
    }

    private static final List<Object> DRAWN = new ArrayList<>();
    private static final List<Seen> ENTITIES = new ArrayList<>();
    private static volatile boolean armed;
    private static volatile boolean collecting;

    private FrameTap() {
    }

    // The next frame that draws anything is kept.
    public static void arm() {
        DRAWN.clear();
        ENTITIES.clear();
        collecting = false;
        armed = true;
    }

    public static void text(GuiTextRenderState text) {
        if (armed) {
            collecting = true;
            DRAWN.add(text);
        }
    }

    public static void element(GuiElementRenderState element) {
        if (armed && element instanceof ColoredRectangleRenderState) {
            collecting = true;
            DRAWN.add(element);
        }
    }

    // The world of a frame is gathered before its interface.
    public static void entities(List<EntityRenderState> states) {
        if (armed) {
            ENTITIES.clear();
            for (EntityRenderState state : states) {
                ENTITIES.add(new Seen(state.entityType, state.nameTag == null ? "" : state.nameTag.getString()));
            }
        }
    }

    public static void frameEnded() {
        if (collecting) {
            armed = false;
        }
    }

    public static List<Object> taken() {
        armed = false;
        return new ArrayList<>(DRAWN);
    }

    public static List<Seen> entitiesTaken() {
        armed = false;
        return new ArrayList<>(ENTITIES);
    }
}
