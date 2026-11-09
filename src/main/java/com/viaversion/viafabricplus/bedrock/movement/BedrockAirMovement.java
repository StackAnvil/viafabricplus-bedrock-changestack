/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.movement;

import com.viaversion.viafabricplus.bedrock.input.BedrockInputPermissions;
import com.viaversion.viafabricplus.bedrock.movement.replay.PhysicalReplayContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.phys.Vec3;
import net.raphimc.viabedrock.api.model.MotionFriction;

/** Ordinary ground and air motion; liquid, glide, flight and mounted paths have separate stages. */
public final class BedrockAirMovement {
    private static final float IMPULSE_CUTOFF_SQUARED = 1.0E-4F;
    private static final float DEGREES_TO_RADIANS = 0.017453292F;

    private BedrockAirMovement() {
    }

    public static boolean applies(final LocalPlayer player) {
        return BedrockInputPermissions.isBedrockConnection() && !player.getAbilities().flying
                && !player.isPassenger() && !player.isFallFlying() && !player.isInWater() && !player.isInLava()
                && PhysicalReplayContext.camera(Minecraft.getInstance().getCameraEntity()) == player;
    }

    /** Adds the relative input impulse in the native float operation order. */
    public static Vec3 accelerate(final Vec3 motion, final Vec3 input, final float speed, final float yaw) {
        final float x = (float) input.x, y = (float) input.y, z = (float) input.z;
        final float lengthSquared = z * z + (x * x + y * y);
        if (IMPULSE_CUTOFF_SQUARED > lengthSquared) {
            // Native leaves its motion untouched here, so the entering doubles survive.
            return motion;
        }
        final float scale = speed / Math.max(1F, (float) Math.sqrt(lengthSquared));
        final float scaledX = x * scale, scaledY = y * scale, scaledZ = z * scale;
        // Native calls CRT sinf/cosf. Java's continuous functions avoid the Mth table; CRT bit parity is unmeasured.
        final float radians = yaw * DEGREES_TO_RADIANS;
        final float sin = (float) Math.sin(radians), cos = (float) Math.cos(radians);
        return new Vec3((float) motion.x + (scaledX * cos - sin * scaledZ), (float) motion.y + scaledY,
                (scaledX * sin + scaledZ * cos) + (float) motion.z);
    }

    public static Vec3 afterCollision(final Vec3 motion) {
        // Gravity handles Y separately. Preserve the surviving doubles until the existing friction stage.
        return new Vec3(MotionFriction.belowCutoff((float) motion.x) ? Math.copySign(0D, motion.x) : motion.x,
                motion.y, MotionFriction.belowCutoff((float) motion.z) ? Math.copySign(0D, motion.z) : motion.z);
    }
}
