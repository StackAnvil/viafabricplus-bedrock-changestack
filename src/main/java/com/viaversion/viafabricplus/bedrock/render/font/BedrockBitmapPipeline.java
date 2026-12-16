/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.render.font;

import net.minecraft.client.gui.GuiPipeline;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.renderpearl.api.GpuFormat;
import com.mojang.renderpearl.api.pipeline.ColorTargetState;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.viaversion.viafabricplus.bedrock.render.BedrockShaderPipelines;
import java.util.Locale;
import java.util.Optional;
import net.minecraft.resources.Identifier;

/** Native point-sampled bitmap, smoothed Unicode, and linearly sampled smooth-font coverage GUI programs. */
public final class BedrockBitmapPipeline {
    static final GuiPipeline GUI = GuiPipeline.of(() -> create(null));
    static final GuiPipeline GUI_SMOOTH = GuiPipeline.of(() -> create("BITMAP_SMOOTH"));
    static final GuiPipeline GUI_COVERAGE = GuiPipeline.of(() -> create("BITMAP_COVERAGE"));

    private BedrockBitmapPipeline() { }

    /** Both smoothed programs sample their atlas with linear filtering. */
    public static boolean isSmoothed(final GuiPipeline pipeline) { return pipeline == GUI_SMOOTH || pipeline == GUI_COVERAGE; }

    private static RenderPipeline create(final String define) {
        final RenderPipeline original = GuiPipeline.TEXT.pipeline();
        final var format = VertexFormat.builder(0);
        for (final var element : original.getVertexFormatBindings().getFirst().getElements()) {
            format.addAttribute(element.name(), element.format());
        }
        format.addAttribute(DefaultVertexFormat.UV1_SEMANTIC_NAME, GpuFormat.RG16_SINT);
        format.addAttribute(DefaultVertexFormat.UV3_SEMANTIC_NAME, GpuFormat.RG32_FLOAT);
        final ColorTargetState[] colors = original.getColorTargetStates().toArray(ColorTargetState[]::new);
        final var snippet = new RenderPipeline.Snippet(original.getShaders(), Optional.of(original.getShaderDefines()),
                Optional.of(original.getBindGroupLayouts()), colors, colors.length, Optional.ofNullable(original.getDepthStencilState()),
                Optional.of(original.getPolygonMode()), Optional.of(original.isCull()),
                original.getVertexFormatBindings().toArray(VertexFormat[]::new), Optional.of(original.getPrimitiveTopology()),
                original.pushConstantSize());
        final var builder = RenderPipeline.builder(snippet)
                .withLocation(Identifier.fromNamespaceAndPath("viafabricplus-bedrock", "pipeline/bitmap_font/" + (define == null ? "bitmap" : define.substring("BITMAP_".length()).toLowerCase(Locale.ROOT))))
                .withVertexShader(Identifier.fromNamespaceAndPath("viafabricplus-bedrock", "core/bedrock_bitmap_font"))
                .withFragmentShader(Identifier.fromNamespaceAndPath("viafabricplus-bedrock", "core/bedrock_bitmap_font"))
                .withVertexBinding(0, format.build());
        if (define != null) builder.withShaderDefine(define);
        return BedrockShaderPipelines.register(builder.build(), original);
    }
}
