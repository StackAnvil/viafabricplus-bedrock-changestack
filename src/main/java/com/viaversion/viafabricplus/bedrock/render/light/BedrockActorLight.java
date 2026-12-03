/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.render.light;

import java.util.function.ToIntFunction;
import net.minecraft.core.BlockPos;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.phys.AABB;

/**
 * The light of a classic actor model. The 1.26.60.5 actor light function 0x1457c9eb0 samples two cells in the actor's
 * x and z column: one just above the top of its box ({@code maxY + 0.01}, 0x1457ca0bc-0x1457ca0dc) and its feet cell
 * ({@code minY}, 0x1457ca102). It keeps the maximum block and the maximum sky level separately. Java samples one cell at
 * the eye, so a lit feet cell or a lit cell above the head leaves a Java actor dark.
 */
public final class BedrockActorLight {
    private static final double TOP_OFFSET = 0.01F;

    private BedrockActorLight() {}

    public static int packedLight(final double x, final double z, final AABB box, final ToIntFunction<BlockPos> block,
                                  final ToIntFunction<BlockPos> sky) {
        final BlockPos top = BlockPos.containing(x, box.maxY + TOP_OFFSET, z);
        final BlockPos feet = BlockPos.containing(x, box.minY, z);
        int blockLight = block.applyAsInt(top);
        int skyLight = sky.applyAsInt(top);
        if (feet.getY() != top.getY()) {
            blockLight = Math.max(blockLight, block.applyAsInt(feet));
            skyLight = Math.max(skyLight, sky.applyAsInt(feet));
        }
        return LightCoordsUtil.pack(blockLight, skyLight);
    }
}
