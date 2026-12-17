/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.appearance;

import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

public final class BedrockImpactParticles {
    private BedrockImpactParticles() {
    }

    /** Bedrock sends the hit point on the face. Java cannot stop a particle that already overlaps it. */
    public static @Nullable Vec3 clearance(final AABB box, final Iterable<VoxelShape> collisions) {
        for (final VoxelShape shape : collisions) {
            for (final AABB block : shape.toAabbs()) {
                if (!block.intersects(box)) continue;
                final Vec3 center = box.getCenter();
                if (center.x == block.minX) return new Vec3(block.minX - box.maxX, 0, 0);
                if (center.x == block.maxX) return new Vec3(block.maxX - box.minX, 0, 0);
                if (center.z == block.minZ) return new Vec3(0, 0, block.minZ - box.maxZ);
                if (center.z == block.maxZ) return new Vec3(0, 0, block.maxZ - box.minZ);
                // The particle's Y origin is its bottom, so a floor hit already clears the block.
                if (box.minY == block.minY) return new Vec3(0, block.minY - box.maxY, 0);
            }
        }
        return null;
    }
}
