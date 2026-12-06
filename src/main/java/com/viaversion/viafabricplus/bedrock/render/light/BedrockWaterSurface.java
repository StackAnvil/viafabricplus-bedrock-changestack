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
 * as texture * water_surface_color * light, with texture alpha * water_surface_transparency.
 */
public final class BedrockWaterSurface {
    /** The vanilla biomes_client.json default water_surface_transparency. */
    static final float SURFACE_TRANSPARENCY = 0.65F;
    // Mean grey and alpha of the vanilla Bedrock textures (still_water_grey, flowing_water_grey) over Java's
    // (water_still, water_flow), so Java's textures draw with the native texture's brightness and opacity.
    private static final float STILL_GREY = 163.98F / 177.09F;
    private static final float STILL_ALPHA = 240F / 180F;
    private static final float FLOWING_GREY = 167.96F / 168.75F;
    private static final float FLOWING_ALPHA = 255F / 180F;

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

    /** The vertex color that draws Java's water texture like the native texture with the native surface alpha. */
    public static int color(final int color, final boolean still) {
        final float grey = still ? STILL_GREY : FLOWING_GREY;
        final float alpha = SURFACE_TRANSPARENCY * (still ? STILL_ALPHA : FLOWING_ALPHA);
        return ARGB.color(Math.round(Math.min(alpha, 1F) * ARGB.alpha(color)), ARGB.scaleRGB(color, grey));
    }
}
