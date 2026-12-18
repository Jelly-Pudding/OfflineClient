package com.jellypudding.offlineclient.render;

import com.jellypudding.offlineclient.OfflineClient;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.renderpearl.api.pipeline.BlendFunction;
import com.mojang.renderpearl.api.pipeline.ColorTargetState;
import com.mojang.renderpearl.api.pipeline.DepthStencilState;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import net.minecraft.client.renderer.BindGroupLayouts;
import net.minecraft.client.renderer.pipeline.RenderPipelines;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.resources.Identifier;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

// Matches the vanilla translucent entity pipeline but skips the depth test.
public final class EntityPipelines {

    // The lit entity snippet the game had before it built its pipelines from parameters.
    static final RenderPipeline.Snippet ENTITY_SNIPPET = RenderPipeline.builder(RenderPipelines.GLOBALS_SNIPPET)
        .withBindGroupLayout(BindGroupLayouts.PROJECTION)
        .withBindGroupLayout(BindGroupLayouts.DYNAMIC_TRANSFORMS)
        .withBindGroupLayout(BindGroupLayouts.FOG)
        .withVertexShader("core/entity")
        .withFragmentShader("core/entity")
        .withBindGroupLayout(BindGroupLayouts.SAMPLER0)
        .withVertexBinding(0, DefaultVertexFormat.ENTITY)
        .withPrimitiveTopology(PrimitiveTopology.QUADS)
        .withDepthStencilState(DepthStencilState.DEFAULT)
        .withBindGroupLayout(BindGroupLayouts.LIGHTING)
        .withBindGroupLayout(BindGroupLayouts.SAMPLER2)
        .buildSnippet();

    private static final RenderPipeline CHAMS = RenderPipeline.builder(ENTITY_SNIPPET)
        .withLocation(Identifier.parse("offlineclient:pipeline/chams"))
        .withShaderDefine("ALPHA_CUTOUT", 0.1f)
        .withShaderDefine("PER_FACE_LIGHTING")
        .withBindGroupLayout(BindGroupLayouts.SAMPLER1)
        .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
        .withCull(false)
        .withDepthStencilState(Optional.empty())
        .build();

    private record Key(Identifier texture, boolean solid) {
    }

    // Only touched from the render thread.
    private static final Map<Key, RenderType> TYPES = new HashMap<>();

    private EntityPipelines() {
    }

    public static RenderType chams(Identifier texture) {
        return TYPES.computeIfAbsent(new Key(texture, solidPhase()), EntityPipelines::create);
    }

    // Improved transparency draws translucent models with pipelines of their own and the model types
    // of the client have none. Whilst it is on they go in with the solid models.
    static boolean solidPhase() {
        return OfflineClient.MC.gameRenderer.useImprovedTransparency();
    }

    private static RenderType create(Key key) {
        RenderSetup.RenderSetupBuilder setup = RenderSetup.nonOitBuilder(CHAMS)
            .withTexture("Sampler0", key.texture())
            .useLightmap()
            .useOverlay()
            .setOutline(RenderSetup.OutlineProperty.AFFECTS_OUTLINE)
            .sortOnUpload();
        if (key.solid()) {
            setup.withForcedSolidModelPhase();
        }
        return RenderType.create("offlineclient:chams", setup.createRenderSetup());
    }
}
