/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.movement;

import net.minecraft.world.phys.Vec3;

/** Native float input impulse shared by ground, air and water travel. */
public final class BedrockMoveRelative {
    private static final float IMPULSE_CUTOFF_SQUARED = 1.0E-4F;
    private static final float DEGREES_TO_RADIANS = 0.017453292F;

    private BedrockMoveRelative() {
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

}
