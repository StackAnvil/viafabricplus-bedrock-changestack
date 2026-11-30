/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.render;

import net.minecraft.core.BlockPos;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.level.BlockAndLightGetter;
import net.minecraft.world.level.LightLayer;

/**
 * Samples light like the native 1.26.60.5 actor submit path. Native Bedrock keeps the maximum block level and the
 * maximum sky level of the anchor cell and its six face neighbours (0x146e82d40 calls light sample 0x1432d0fd0 at
 * x+-1, y+-1 and z+-1), then packs both maxima. Java's light getter answers the level default for cells outside the
 * loaded level, which matches the native fallback at the sampled cell.
 */
final class BedrockHeldItemLighting {

    private static final int[][] NEIGHBOUR_OFFSETS = {
            {0, 0, 0},
            {1, 0, 0}, {-1, 0, 0},
            {0, 1, 0}, {0, -1, 0},
            {0, 0, 1}, {0, 0, -1}
    };

    private BedrockHeldItemLighting() {}

    static int packedLight(final BlockAndLightGetter level, final BlockPos anchor) {
        int block = 0;
        int sky = 0;
        for (final int[] offset : NEIGHBOUR_OFFSETS) {
            final BlockPos pos = offset[0] == 0 && offset[1] == 0 && offset[2] == 0
                    ? anchor : anchor.offset(offset[0], offset[1], offset[2]);
            block = Math.max(block, level.getBrightness(LightLayer.BLOCK, pos));
            sky = Math.max(sky, level.getBrightness(LightLayer.SKY, pos));
        }
        return LightCoordsUtil.pack(block, sky);
    }
}
