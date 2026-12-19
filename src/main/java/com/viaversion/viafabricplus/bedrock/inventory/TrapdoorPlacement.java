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

package com.viaversion.viafabricplus.bedrock.inventory;

import net.minecraft.core.Direction;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Half;

/** Placement orientation survives changes to the hit face and selected trapdoor material. */
public final class TrapdoorPlacement {
    private Direction facing;
    private Half half;
    private BlockPos support;
    private Vec3 initialHit;

    public boolean active() {
        return this.facing != null;
    }

    public void remember(final BlockState state, final BlockPos support, final Vec3 hit) {
        if (!this.active() && state.getBlock() instanceof TrapDoorBlock) {
            this.facing = state.getValue(TrapDoorBlock.FACING);
            this.half = state.getValue(TrapDoorBlock.HALF);
            this.support = support.immutable();
            this.initialHit = hit;
        }
    }

    public boolean allows(final BlockPos target, final BlockState state) {
        return !this.active() || state.getBlock() instanceof TrapDoorBlock || target.equals(this.support);
    }

    public BlockState apply(final BlockState state) {
        return this.active() && state.getBlock() instanceof TrapDoorBlock
            ? state.setValue(TrapDoorBlock.FACING, this.facing).setValue(TrapDoorBlock.HALF, this.half) : state;
    }

    // Native held snapping reuses the first world hit, even outside the current target cube.
    public Vec3 clickPosition(final BlockPos target, final Vec3 hit) {
        return (this.active() ? this.initialHit : hit).subtract(Vec3.atLowerCornerOf(target));
    }

    public void clear() {
        this.facing = null;
        this.half = null;
        this.support = null;
        this.initialHit = null;
    }
}
