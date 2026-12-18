package com.jellypudding.offlineclient.render;

import com.jellypudding.offlineclient.OfflineClient;
import com.jellypudding.offlineclient.util.BoundedMap;
import com.jellypudding.offlineclient.util.ChatUtil;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.textures.FilterMode;
import net.minecraft.client.renderer.RenderPassLayouts;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.texture.ExternalTextureProvider;
import net.minecraft.client.renderer.texture.TextureResources;
import net.minecraft.resources.Identifier;

import java.util.Map;

// The picture is fixed to the screen and the model only decides where it shows.
public final class ChamsPicture {

    private static final Identifier BUILT_IN = Identifier.parse("offlineclient:textures/chams_picture.png");
    private static final Identifier OWN = Identifier.parse("offlineclient:chams_picture");

    // Model textures come from every skin the server sends. The type least lately used goes first.
    private static final int MOST_TYPES = 256;

    private record Key(Identifier texture, Identifier picture, boolean throughWalls, boolean solid) {
    }

    // Render thread only.
    private static final Map<Key, RenderType> TYPES = new BoundedMap<>(MOST_TYPES, true);

    private static Identifier picture = BUILT_IN;
    // The game frees no texture it was handed.
    private static TextureResources own;
    private static boolean warned;

    private ChamsPicture() {
    }

    // Null when the picture shader cannot be made and the model keeps its own fill.
    public static RenderType renderType(Identifier texture, boolean throughWalls) {
        if (ShaderPipelines.compiled(pipeline(throughWalls), RenderPassLayouts.COLOR_DEPTH.subpass(0)) == null) {
            if (!warned) {
                warned = true;
                ChatUtil.error("The Chams picture could not be drawn. Models keep their own skin until the game restarts.");
            }
            return null;
        }
        return TYPES.computeIfAbsent(new Key(texture, picture, throughWalls, EntityPipelines.solidPhase()),
            ChamsPicture::create);
    }

    // Null goes back to the picture the client comes with.
    public static void show(NativeImage pixels) {
        if (pixels == null) {
            if (picture == OWN) {
                OfflineClient.MC.getTextureManager().release(OWN);
                own.close();
                own = null;
                picture = BUILT_IN;
            }
            return;
        }
        TextureResources old = own;
        try (pixels) {
            own = TextureResources.from2dImage(() -> "OfflineClient Chams picture", pixels);
        }
        OfflineClient.MC.getTextureManager().registerProvider(OWN, new ExternalTextureProvider(own));
        if (old != null) {
            old.close();
        }
        picture = OWN;
    }

    // The model texture cuts out the shape and gives the outline pass the model.
    private static RenderType create(Key key) {
        RenderSetup.RenderSetupBuilder setup = RenderSetup.nonOitBuilder(pipeline(key.throughWalls()))
            .withTexture("Sampler0", key.texture())
            .withTexture(ShaderPipelines.PICTURE_SAMPLER, key.picture(),
                () -> RenderSystem.getSamplerCache().getRepeat(FilterMode.LINEAR))
            .setOutline(RenderSetup.OutlineProperty.AFFECTS_OUTLINE)
            .sortOnUpload();
        if (key.solid()) {
            setup.withForcedSolidModelPhase();
        }
        return RenderType.create("offlineclient:chams_picture", setup.createRenderSetup());
    }

    private static RenderPipeline pipeline(boolean throughWalls) {
        return throughWalls ? ShaderPipelines.CHAMS_PICTURE_THROUGH_WALLS : ShaderPipelines.CHAMS_PICTURE;
    }
}
