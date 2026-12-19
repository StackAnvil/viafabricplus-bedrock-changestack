/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2021-2026 the original authors
 *                         - Florian Reuth <git@florianreuth.de>
 *                         - RK_01/RaphiMC
 * Copyright (C) 2023-2026 ViaVersion and contributors
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>.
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
