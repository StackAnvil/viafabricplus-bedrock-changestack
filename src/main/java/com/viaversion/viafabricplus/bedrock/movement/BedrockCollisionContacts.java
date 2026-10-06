/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.movement;

import net.minecraft.core.Direction;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.raphimc.viabedrock.api.model.CollisionContact;
import net.raphimc.viabedrock.protocol.model.Position3f;

public final class BedrockCollisionContacts {

    private BedrockCollisionContacts() {
    }

    public static double collide(final VoxelShape shape, final Direction.Axis axis, final AABB box, final double distance) {
        if (distance == 0 || shape.isEmpty()) {
            return distance;
        }
        final CollisionContact.Box moving = nativeBox(box);
        double result = distance;
        for (final AABB obstacle : shape.toAabbs()) {
            final Position3f requested = switch (axis) {
                case X -> new Position3f((float) result, 0F, 0F);
                case Y -> new Position3f(0F, (float) result, 0F);
                case Z -> new Position3f(0F, 0F, (float) result);
            };
            final Position3f clipped = CollisionContact.clip(nativeBox(obstacle), moving, requested);
            if (clipped != requested) {
                result = switch (axis) {
                    case X -> clipped.x();
                    case Y -> clipped.y();
                    case Z -> clipped.z();
                };
                if (result == 0) {
                    break;
                }
            }
        }
        return result;
    }

    private static CollisionContact.Box nativeBox(final AABB box) {
        return new CollisionContact.Box((float) box.minX, (float) box.minY, (float) box.minZ, (float) box.maxX, (float) box.maxY, (float) box.maxZ);
    }

}
