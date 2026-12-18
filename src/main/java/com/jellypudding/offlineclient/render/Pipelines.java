package com.jellypudding.offlineclient.render;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.renderpearl.api.pipeline.BlendFunction;
import com.mojang.renderpearl.api.pipeline.ColorTargetState;
import com.mojang.renderpearl.api.pipeline.CompareOp;
import com.mojang.renderpearl.api.pipeline.DepthStencilState;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import net.minecraft.client.renderer.BindGroupLayouts;
import net.minecraft.client.renderer.pipeline.RenderPipelines;
import net.minecraft.client.renderer.rendertype.LayeringTransform;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.resources.Identifier;

import java.util.Optional;

public final class Pipelines {

    // The debug fill snippet the game had before it built its pipelines from parameters.
    static final RenderPipeline.Snippet DEBUG_FILLED_SNIPPET = RenderPipeline
        .builder(RenderPipelines.GLOBALS_SNIPPET)
        .withBindGroupLayout(BindGroupLayouts.PROJECTION)
        .withBindGroupLayout(BindGroupLayouts.DYNAMIC_TRANSFORMS)
        .withVertexShader("core/position_color")
        .withFragmentShader("core/position_color")
        .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
        .withVertexBinding(0, DefaultVertexFormat.POSITION_COLOR)
        .withPrimitiveTopology(PrimitiveTopology.QUADS)
        .withDepthStencilState(new DepthStencilState(CompareOp.GREATER_THAN_OR_EQUAL, false))
        .withCull(false)
        .buildSnippet();

    // Vanilla lines with custom shaders that skip fog.
    private static final RenderPipeline.Snippet LINE_SNIPPET = RenderPipeline
        .builder(RenderPipelines.GLOBALS_SNIPPET)
        .withBindGroupLayout(BindGroupLayouts.PROJECTION)
        .withBindGroupLayout(BindGroupLayouts.DYNAMIC_TRANSFORMS)
        .withVertexShader(Identifier.parse("offlineclient:core/lines"))
        .withFragmentShader(Identifier.parse("offlineclient:core/lines"))
        .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
        .withCull(false)
        .withVertexBinding(0, DefaultVertexFormat.POSITION_COLOR_NORMAL_LINE_WIDTH)
        .withPrimitiveTopology(PrimitiveTopology.LINES)
        .buildSnippet();

    private static final RenderPipeline LINE_PIPELINE = RenderPipeline.builder(LINE_SNIPPET)
        .withLocation(Identifier.parse("offlineclient:pipeline/lines"))
        .withDepthStencilState(DepthStencilState.DEFAULT)
        .build();

    private static final RenderPipeline LINE_PIPELINE_THROUGH_WALLS = RenderPipeline.builder(LINE_SNIPPET)
        .withLocation(Identifier.parse("offlineclient:pipeline/lines_through_walls"))
        .withDepthStencilState(Optional.empty())
        .build();

    private static final RenderPipeline FILL_PIPELINE = RenderPipeline.builder(DEBUG_FILLED_SNIPPET)
        .withLocation(Identifier.parse("offlineclient:pipeline/fill"))
        .withDepthStencilState(DepthStencilState.DEFAULT)
        .withCull(true)
        .build();

    private static final RenderPipeline FILL_PIPELINE_THROUGH_WALLS = RenderPipeline.builder(DEBUG_FILLED_SNIPPET)
        .withLocation(Identifier.parse("offlineclient:pipeline/fill_through_walls"))
        .withDepthStencilState(Optional.empty())
        .withCull(true)
        .build();

    public static final RenderType LINES = RenderType.create("offlineclient:lines",
        RenderSetup.nonOitBuilder(LINE_PIPELINE)
            .setLayeringTransform(LayeringTransform.VIEW_OFFSET_Z_LAYERING)
            .createRenderSetup());

    public static final RenderType LINES_THROUGH_WALLS = RenderType.create(
        "offlineclient:lines_through_walls",
        RenderSetup.nonOitBuilder(LINE_PIPELINE_THROUGH_WALLS)
            .setLayeringTransform(LayeringTransform.VIEW_OFFSET_Z_LAYERING)
            .createRenderSetup());

    public static final RenderType FILL = RenderType.create("offlineclient:fill",
        RenderSetup.nonOitBuilder(FILL_PIPELINE).sortOnUpload().createRenderSetup());

    public static final RenderType FILL_THROUGH_WALLS = RenderType.create(
        "offlineclient:fill_through_walls",
        RenderSetup.nonOitBuilder(FILL_PIPELINE_THROUGH_WALLS).sortOnUpload().createRenderSetup());

    private Pipelines() {
    }

    public static RenderType lines(boolean throughWalls) {
        return throughWalls ? LINES_THROUGH_WALLS : LINES;
    }

    public static RenderType fill(boolean throughWalls) {
        return throughWalls ? FILL_THROUGH_WALLS : FILL;
    }
}
