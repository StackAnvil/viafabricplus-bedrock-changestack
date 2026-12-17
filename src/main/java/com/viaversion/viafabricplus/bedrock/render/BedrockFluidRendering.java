/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.render;

import com.viaversion.viafabricplus.bedrock.appearance.BedrockNativeBlocks;
import com.viaversion.viafabricplus.bedrock.injection.access.IBedrockNativeFluidView;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.FluidState;

/** Supplies native fluid without replacing the primary block used for geometry and occlusion. */
public final class BedrockFluidRendering {
    private BedrockFluidRendering() {}

    public static FluidState fluid(final BlockGetter level, final BlockPos position, final FluidState fallback) {
        return fluid(level, position.getX(), position.getY(), position.getZ(), fallback);
    }

    public static FluidState fluid(final BlockGetter level, final int x, final int y, final int z, final FluidState fallback) {
        final FluidState nativeFluid;
        if (level instanceof IBedrockNativeFluidView view) {
            nativeFluid = view.viaFabricPlusBedrock$fluidState(x, y, z);
        } else if (level instanceof Level world) {
            nativeFluid = BedrockNativeBlocks.fluidState(world, x, y, z);
        } else {
            nativeFluid = null;
        }
        return nativeFluid != null ? nativeFluid : fallback;
    }
}
