/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.render;

import com.mojang.renderpearl.api.pipeline.ColorTargetState;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import com.viaversion.viafabricplus.bedrock.injection.access.IBedrockActorRenderType;
import java.util.List;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.BindGroupLayouts;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.resources.Identifier;

public final class BedrockActorRenderTypes {
    public static final List<RenderPipeline> PIPELINES = List.of(pipeline(false, false), pipeline(true, false), pipeline(false, true), pipeline(true, true));

    private BedrockActorRenderTypes() {
    }

    private static RenderPipeline pipeline(final boolean cull, final boolean ignoreLighting) {
        final var builder = RenderPipeline.builder(RenderPipelines.ENTITY_SNIPPET)
            .withLocation(Identifier.fromNamespaceAndPath("viafabricplus-bedrock", "pipeline/actor_" + cull + "_" + ignoreLighting))
            .withVertexShader(Identifier.fromNamespaceAndPath("viafabricplus-bedrock", "core/bedrock_actor"))
            .withFragmentShader(Identifier.fromNamespaceAndPath("viafabricplus-bedrock", "core/bedrock_actor"))
            .withBindGroupLayout(BindGroupLayouts.SAMPLER1)
            .withColorTargetState(ColorTargetState.DEFAULT)
            .withCull(cull);
        if (ignoreLighting) {
            builder.withShaderDefine("IGNORE_LIGHTING");
        }
        return builder.build();
    }

    public static RenderType create(final Identifier texture, final String material, final boolean ignoreLighting, final float multiplier) {
        final boolean cull = "entity_alphatest_one_sided".equals(material);
        final RenderPipeline pipeline = PIPELINES.get((ignoreLighting ? 2 : 0) + (cull ? 1 : 0));
        final RenderType type = RenderType.create("bedrock_actor", RenderSetup.builder(pipeline)
            .withTexture("Sampler0", texture).useLightmap().useOverlay().createRenderSetup());
        ((IBedrockActorRenderType) type).bedrock$lightColorMultiplier(multiplier);
        return type;
    }
}
