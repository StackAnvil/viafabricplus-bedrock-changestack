/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/florianreuth/viafabricplus-bedrock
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

package com.viaversion.viafabricplus.bedrock.movement;

import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class BedrockFluidPhysics {

    private BedrockFluidPhysics() {
    }

    public static BlockPos aboveBodyCenter(final AABB box) {
        // The native trigger calculates its center in single precision before flooring each coordinate.
        final float x = (float) box.minX + ((float) box.maxX - (float) box.minX) * 0.5F;
        final float y = (float) box.minY + ((float) box.maxY - (float) box.minY) * 0.5F;
        final float z = (float) box.minZ + ((float) box.maxZ - (float) box.minZ) * 0.5F;
        return BlockPos.containing(x, y, z).above();
    }

    public static boolean shouldCapSwimming(final double lookY, final boolean breathingInLiquid) {
        return lookY > 0 && !breathingInLiquid;
    }

    public static boolean canRemainSwimmingAtSurface(final Vec3 look) {
        final float x = (float) look.x;
        final float z = (float) look.z;
        final float angle = (float) Math.acos(x * x + z * z) * Mth.RAD_TO_DEG;
        return angle <= 45F || look.y <= 0;
    }

    public static boolean canStartSwimming(final double lookY, final boolean breathingInAir, final boolean airAboveBodyCenter) {
        return lookY < 0.15F || (!breathingInAir && !airAboveBodyCenter);
    }

    public static AABB interactionBox(final AABB box) {
        final double inset = Math.min(0.4, box.getYsize() * 0.5);
        return new AABB(box.minX, box.minY + inset, box.minZ, box.maxX, box.maxY - inset, box.maxZ);
    }

}
