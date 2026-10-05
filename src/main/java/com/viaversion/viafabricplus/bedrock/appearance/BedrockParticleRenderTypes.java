/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.appearance;

import com.mojang.renderpearl.api.pipeline.ColorTargetState;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import com.mojang.renderpearl.api.vertex.VertexFormat;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;

import java.util.List;
import java.util.Optional;

/** Native opaque and alpha-test particles retain depth writes and leave destination alpha unchanged. */
public final class BedrockParticleRenderTypes {
    private static final RenderPipeline OPAQUE = pipeline(false), ALPHA = pipeline(true);
    public static final List<RenderPipeline> PIPELINES = List.of(OPAQUE, ALPHA);

    private BedrockParticleRenderTypes() {}

    static RenderPipeline pipeline(final String material) {
        return switch (material) {
            case "particles_opaque" -> OPAQUE;
            case "particles_alpha" -> ALPHA;
            default -> throw new IllegalArgumentException("Particle material requires a different render pass");
        };
    }

    private static RenderPipeline pipeline(final boolean alphaTest) {
        final var original = RenderPipelines.OPAQUE_PARTICLE;
        final ColorTargetState[] colors = original.getColorTargetStates().toArray(ColorTargetState[]::new);
        final var snippet = new RenderPipeline.Snippet(original.getShaders(),
                Optional.of(original.getShaderDefines()), Optional.of(original.getBindGroupLayouts()), colors, colors.length,
                Optional.ofNullable(original.getDepthStencilState()), Optional.of(original.getPolygonMode()),
                Optional.of(original.isCull()), original.getVertexFormatBindings().toArray(VertexFormat[]::new),
                Optional.of(original.getPrimitiveTopology()), original.pushConstantSize());
        final var builder = RenderPipeline.builder(snippet)
                .withLocation(Identifier.fromNamespaceAndPath("viafabricplus-bedrock", "pipeline/particle_" + (alphaTest ? "alpha" : "opaque")))
                .withFragmentShader(Identifier.fromNamespaceAndPath("viafabricplus-bedrock", "core/bedrock_particle"))
                .withColorTargetState(new ColorTargetState(Optional.empty(), ColorTargetState.DEFAULT.format(), ColorTargetState.WRITE_COLOR))
                .withCull(true);
        if (alphaTest) builder.withShaderDefine("ALPHA_TEST");
        return builder.build();
    }
}
