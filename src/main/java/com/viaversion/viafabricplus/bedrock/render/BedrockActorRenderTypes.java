/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.render;

import com.mojang.renderpearl.api.pipeline.ColorTargetState;
import com.mojang.renderpearl.api.pipeline.BlendFactor;
import com.mojang.renderpearl.api.pipeline.BlendFunction;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import com.viaversion.viafabricplus.bedrock.injection.access.IBedrockActorRenderType;
import com.viaversion.viafabricplus.ViaFabricPlus;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.BindGroupLayouts;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.Level;
import net.raphimc.viabedrock.protocol.data.enums.Dimension;
import net.raphimc.viabedrock.protocol.storage.ChunkTracker;

public final class BedrockActorRenderTypes {
    public static final List<RenderPipeline> PIPELINES = List.of(
        pipeline(false, false, false, false), pipeline(true, false, false, false),
        pipeline(false, true, false, false), pipeline(true, true, false, false),
        pipeline(false, false, true, false), pipeline(true, false, true, false),
        pipeline(false, true, true, false), pipeline(true, true, true, false),
        pipeline(false, false, false, true), pipeline(true, false, false, true),
        pipeline(false, false, true, true), pipeline(true, false, true, true),
        pipeline(false, false, false, false, true), pipeline(true, false, false, false, true),
        pipeline(false, true, false, false, true), pipeline(true, true, false, false, true),
        pipeline(false, false, true, false, true), pipeline(true, false, true, false, true),
        pipeline(false, true, true, false, true), pipeline(true, true, true, false, true));

    private BedrockActorRenderTypes() {
    }

    private static RenderPipeline pipeline(final boolean cull, final boolean ignoreLighting, final boolean emissive, final boolean netherLighting) {
        return pipeline(cull, ignoreLighting, emissive, netherLighting, false);
    }

    private static RenderPipeline pipeline(final boolean cull, final boolean ignoreLighting, final boolean emissive,
                                           final boolean netherLighting, final boolean gui) {
        final var builder = RenderPipeline.builder(RenderPipelines.ENTITY_SNIPPET)
            .withLocation(Identifier.fromNamespaceAndPath("viafabricplus-bedrock", "pipeline/actor_" + cull + "_" + ignoreLighting + "_" + emissive + "_" + netherLighting + (gui ? "_gui" : "")))
            .withVertexShader(Identifier.fromNamespaceAndPath("viafabricplus-bedrock", "core/bedrock_actor"))
            .withFragmentShader(Identifier.fromNamespaceAndPath("viafabricplus-bedrock", "core/bedrock_actor"))
            .withBindGroupLayout(BindGroupLayouts.SAMPLER1)
            .withColorTargetState(ColorTargetState.DEFAULT)
            .withCull(cull);
        if (gui) {
            builder.withShaderDefine("GUI_PORTRAIT").withColorTargetState(new ColorTargetState(
                new BlendFunction(BlendFactor.SRC_ALPHA, BlendFactor.ONE_MINUS_SRC_ALPHA,
                    BlendFactor.ONE, BlendFactor.ONE_MINUS_SRC_ALPHA)));
        }
        if (ignoreLighting) {
            builder.withShaderDefine("IGNORE_LIGHTING");
        }
        if (netherLighting) {
            builder.withShaderDefine("NETHER_LIGHTING");
        }
        if (emissive) {
            builder.withShaderDefine("USE_EMISSIVE");
        }
        // Lighting bypass is an ordinary cutout draw, not the shader pack's glowing-eyes effect.
        final var shaderPipeline = gui ? RenderPipelines.ENTITY_TRANSLUCENT : emissive ? RenderPipelines.EYES
            : ignoreLighting ? RenderPipelines.ENTITY_CUTOUT_Z_OFFSET
            : cull ? RenderPipelines.ENTITY_CUTOUT_CULL : RenderPipelines.ENTITY_CUTOUT;
        return BedrockShaderPipelines.register(builder.build(), shaderPipeline, emissive ? Float.NaN : 0.5F);
    }

    public static int lightCoords(final int light, final boolean ignoreLighting) {
        return ignoreLighting ? net.minecraft.util.LightCoordsUtil.FULL_BRIGHT : light;
    }

    public static boolean usesNetherLighting() {
        final var connection = ViaFabricPlus.api().userConnection();
        if (connection != null && connection.has(ChunkTracker.class)) {
            return connection.get(ChunkTracker.class).getDimension() == Dimension.NETHER;
        }
        // A Java connection through ViaProxy retains the canonical dimension identity.
        final var level = Minecraft.getInstance().level;
        return level != null && level.dimension().equals(Level.NETHER);
    }

    public static RenderType create(final Identifier texture, final boolean cull, final boolean ignoreLighting, final boolean emissive, final float multiplier, final BedrockActorUvTransform uv, final boolean netherLighting) {
        final RenderType type = RenderType.create("bedrock_actor", RenderSetup.builder(selectPipeline(cull, ignoreLighting, emissive, netherLighting))
            .withTexture("Sampler0", texture).useLightmap().useOverlay().createRenderSetup());
        ((IBedrockActorRenderType) type).bedrock$lightColorMultiplier(multiplier);
        ((IBedrockActorRenderType) type).bedrock$uvTransform(uv);
        if (emissive) BedrockShaderEmission.register(type, texture, cull, ignoreLighting, multiplier, uv, netherLighting);
        return type;
    }

    public static RenderType createGui(final Identifier texture, final boolean cull, final boolean ignoreLighting,
                                       final boolean emissive, final float multiplier, final BedrockActorUvTransform uv) {
        final var type = RenderType.create("bedrock_gui_actor", RenderSetup.builder(selectGuiPipeline(cull, ignoreLighting, emissive))
            .withTexture("Sampler0", texture).useLightmap().useOverlay().createRenderSetup());
        ((IBedrockActorRenderType) type).bedrock$lightColorMultiplier(multiplier);
        ((IBedrockActorRenderType) type).bedrock$uvTransform(uv);
        return type;
    }

    static RenderPipeline selectGuiPipeline(final boolean cull, final boolean ignoreLighting, final boolean emissive) {
        return PIPELINES.get(12 + (emissive ? 4 : 0) + (ignoreLighting ? 2 : 0) + (cull ? 1 : 0));
    }

    static RenderPipeline selectPipeline(final boolean cull, final boolean ignoreLighting, final boolean emissive, final boolean netherLighting) {
        final int lightingFamily = netherLighting && !ignoreLighting ? 8 + (emissive ? 2 : 0)
            : (emissive ? 4 : 0) + (ignoreLighting ? 2 : 0);
        return PIPELINES.get(lightingFamily + (cull ? 1 : 0));
    }
}
