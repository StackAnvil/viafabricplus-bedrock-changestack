/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.movement;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Native ActorMove stores the box before FinalizeMove derives the actor position. */
public final class BedrockMovementPosition {
    private BedrockMovementPosition() {
    }

    public static boolean applies(final LocalPlayer player) {
        return BedrockGroundState.applies(player) && !player.getAbilities().flying && !player.isFallFlying();
    }

    public static AABB round(final AABB box) {
        return new AABB((float) box.minX, (float) box.minY, (float) box.minZ,
                (float) box.maxX, (float) box.maxY, (float) box.maxZ);
    }

    public static Result advance(final AABB box, final Vec3 resolved) {
        final float x = (float) resolved.x;
        final float y = (float) resolved.y;
        final float z = (float) resolved.z;
        final AABB moved = new AABB((float) box.minX + x, (float) box.minY + y, (float) box.minZ + z,
                (float) box.maxX + x, (float) box.maxY + y, (float) box.maxZ + z);
        // Java stores feet Y. The existing packet conversion adds the native origin offset.
        final Vec3 position = new Vec3(((float) moved.minX + (float) moved.maxX) * 0.5F,
                moved.minY, ((float) moved.minZ + (float) moved.maxZ) * 0.5F);
        return new Result(moved, position);
    }

    public record Result(AABB bounds, Vec3 position) {
    }
}
