/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.render.light;

import net.minecraft.util.ARGB;
import net.minecraft.util.LightCoordsUtil;

/**
 * Native classic water shading. The renderchunk material multiplies the texture by the vertex color, so water draws
 * as texture * water_surface_color * light, with texture alpha * water_surface_transparency. Its vertex shader then
 * moves the transparency toward opaque with camera distance, which the add-on's terrain shaders reproduce in
 * {@code bedrock_water.glsl} from the alpha that {@link #color} encodes.
 */
public final class BedrockWaterSurface {
    /** The vanilla biomes_client.json default water_surface_transparency. */
    static final float SURFACE_TRANSPARENCY = 0.65F;
    // Mean grey of the vanilla Bedrock textures (still_water_grey, flowing_water_grey) over Java's (water_still,
    // water_flow), so Java's textures draw with the native texture's brightness. bedrock_water.glsl scales the alpha.
    private static final float STILL_GREY = 163.98F / 177.09F;
    private static final float FLOWING_GREY = 167.96F / 168.75F;

    private BedrockWaterSurface() {
    }

    /**
     * Native light at a top-face vertex: the block and sky levels of the four cells above the water that meet at the
     * vertex, each averaged and rounded half up. Cells are given as Java light coordinates.
     */
    public static int topVertexLight(final int first, final int second, final int third, final int fourth) {
        final int block = LightCoordsUtil.block(first) + LightCoordsUtil.block(second) + LightCoordsUtil.block(third) + LightCoordsUtil.block(fourth);
        final int sky = LightCoordsUtil.sky(first) + LightCoordsUtil.sky(second) + LightCoordsUtil.sky(third) + LightCoordsUtil.sky(fourth);
        return LightCoordsUtil.pack(block + 2 >> 2, sky + 2 >> 2);
    }

    /**
     * The vertex color that draws Java's water texture like the native texture. Its alpha byte stays below 254, which
     * marks it as water for the terrain shaders: the upper bits carry the surface transparency in 126ths and the low
     * bit is set for flowing water, whose native texture is opaque.
     */
    public static int color(final int color, final boolean still) {
        final int transparency = Math.round(Math.clamp(SURFACE_TRANSPARENCY, 0F, 1F) * 126F);
        return ARGB.color(transparency << 1 | (still ? 0 : 1), ARGB.scaleRGB(color, still ? STILL_GREY : FLOWING_GREY));
    }
}
