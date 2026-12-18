package com.jellypudding.offlineclient.render;

import com.jellypudding.offlineclient.OfflineClient;
import net.minecraft.resources.Identifier;

// Terrain is drawn without an alpha of its own and XRay and WallHack need one for the blocks they
// show faintly. SectionBufferBuilderMixin keeps it in the spare byte below the colour of a face
// and the terrain shader is changed here to read it.
public final class TerrainAlpha {

    private static final Identifier SHADER = Identifier.withDefaultNamespace("shaders/core/terrain.vsh");
    private static final String OPAQUE = "vec4(unpackUnorm(colorPacked).yzw * brightness, 1.0f)";
    private static final String KEPT =
        "vec4(unpackUnorm(colorPacked).yzw * brightness, unpackUnorm(colorPacked).x)";

    // False under a resource pack whose terrain shader is not the game's. Faint blocks are then
    // left out. Set by the thread that loads the shaders.
    private static volatile boolean read;

    private TerrainAlpha() {
    }

    public static String teach(Identifier location, String source) {
        if (!location.equals(SHADER)) {
            return source;
        }
        read = source.contains(OPAQUE);
        if (!read) {
            OfflineClient.LOG.warn("The terrain shader in use cannot draw see through blocks");
        }
        return source.replace(OPAQUE, KEPT);
    }

    public static boolean read() {
        return read;
    }
}
