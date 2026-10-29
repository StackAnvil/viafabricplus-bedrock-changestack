/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.render.font;

import com.mojang.blaze3d.font.GlyphInfo;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import com.viaversion.viafabricplus.bedrock.render.font.BedrockBitmapFont.Cell;
import com.viaversion.viafabricplus.bedrock.screen.ui.NativeUiViewport;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.font.TextRenderable;
import net.minecraft.client.gui.font.glyphs.BakedGlyph;
import net.minecraft.client.gui.font.glyphs.BakedSheetGlyph;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.network.chat.Style;
import org.joml.Matrix4fc;

/** Carries native cell bounds through GUI text while retaining Java's styled glyph geometry. */
final class BedrockBitmapGlyph implements BakedGlyph {
    private final BakedSheetGlyph glyph;
    private final Cell cell;
    private final boolean smooth;

    BedrockBitmapGlyph(final BakedSheetGlyph glyph, final Cell cell, final boolean smooth) {
        this.smooth = smooth;
        this.glyph = glyph;
        this.cell = cell;
    }

    @Override
    public GlyphInfo info() { return this.glyph.info(); }

    @Override
    public TextRenderable.Styled createGlyph(final float x, final float y, final int color, final int shadowColor,
                                             final Style style, final float boldOffset, final float shadowOffset) {
        return new Instance(this.glyph.createGlyph(x, y, color, shadowColor, style, boldOffset, shadowOffset), this.cell,
                this.smooth && NativeUiViewport.current().scale() == 1);
    }

    private record Instance(TextRenderable.Styled source, Cell cell, boolean smooth) implements TextRenderable.Styled {
        @Override
        public void render(final Matrix4fc pose, final VertexConsumer vertices, final int light, final boolean inverseDepth) {
            this.source.render(pose, inverseDepth ? new CellVertices(vertices, this.cell, Minecraft.getInstance().getWindow().getGuiScale()) : vertices, light, inverseDepth);
        }

        @Override public RenderType renderType(final Font.DisplayMode mode) { return this.source.renderType(mode); }
        @Override public GpuTextureView textureView() { return this.source.textureView(); }
        @Override public RenderPipeline guiPipeline() { return this.smooth ? BedrockBitmapPipeline.GUI_SMOOTH : BedrockBitmapPipeline.GUI; }
        @Override public Style style() { return this.source.style(); }
        @Override public float left() { return this.source.left(); }
        @Override public float top() { return this.source.top(); }
        @Override public float right() { return this.source.right(); }
        @Override public float bottom() { return this.source.bottom(); }
        @Override public float activeLeft() { return this.source.activeLeft(); }
        @Override public float activeTop() { return this.source.activeTop(); }
        @Override public float activeRight() { return this.source.activeRight(); }
        @Override public float activeBottom() { return this.source.activeBottom(); }
    }

    /** D3D11 sets up interpolation on positions snapped to the nearest even n.8 raster coordinate. */
    static float rasterSnap(final float value, final int guiScale) {
        final float rasterScale = 256 * guiScale;
        return (float) Math.rint(value * rasterScale) / rasterScale;
    }

    /**
     * Carries native vertex precision and top-edge coverage into Java's offscreen GUI target.
     * One native 8-bit raster step selects the top half-pixel edge; the shader cancels its UV displacement.
     */
    private record CellVertices(VertexConsumer target, Cell cell, int guiScale) implements VertexConsumer {
        @Override public VertexConsumer addVertex(final float x, final float y, final float z) {
            this.target.addVertex(rasterSnap(x, this.guiScale),
                rasterSnap(y, this.guiScale) - 1F / (256 * this.guiScale), z);
            return this;
        }
        @Override public VertexConsumer addVertex(final Matrix4fc pose, final float x, final float y, final float z) {
            return VertexConsumer.super.addVertex(pose, half(x), half(y), half(z));
        }
        private static float half(final float value) {
            return Float.float16ToFloat(Float.floatToFloat16(value));
        }
        @Override public VertexConsumer setColor(final int r, final int g, final int b, final int a) {
            this.target.setColor(r, g, b, a);
            return this;
        }
        @Override public VertexConsumer setColor(final int color) { this.target.setColor(color); return this; }
        @Override public VertexConsumer setUv(final float u, final float v) {
            this.target.setUv(u, v).setUv1(this.cell.x(), this.cell.y()).setUv3(this.cell.width(), this.cell.height());
            return this;
        }
        @Override public VertexConsumer setUv1(final int u, final int v) { this.target.setUv1(u, v); return this; }
        @Override public VertexConsumer setUv2(final int u, final int v) { this.target.setUv2(u, v); return this; }
        @Override public VertexConsumer setUv3(final float u, final float v) { this.target.setUv3(u, v); return this; }
        @Override public VertexConsumer setNormal(final float x, final float y, final float z) {
            this.target.setNormal(x, y, z);
            return this;
        }
        @Override public VertexConsumer setLineWidth(final float width) { this.target.setLineWidth(width); return this; }
    }
}
