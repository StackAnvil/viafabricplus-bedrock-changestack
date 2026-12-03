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
    private BedrockAirMovement() {
    }

    public static boolean applies(final LocalPlayer player) {
        return usesNativeMotionCutoff(player) && !player.isInWater() && !player.isInLava();
    }

    /**
     * Native walking and swimming keep only the post-collision 2^-23 cutoff of {@link #afterCollision}. Java's 0.003
     * stop speed would end a release coast in water or lava early, while native keeps sliding by 0.8 or 0.5 per tick.
     */
    public static boolean usesNativeMotionCutoff(final LocalPlayer player) {
        return BedrockInputPermissions.isBedrockConnection() && !player.getAbilities().flying
                && !player.isPassenger() && !player.isFallFlying()
                && PhysicalReplayContext.camera(Minecraft.getInstance().getCameraEntity()) == player;
    }

    public static Vec3 afterCollision(final Vec3 motion) {
        // Gravity handles Y separately. Preserve the surviving doubles until the existing friction stage.
        return new Vec3(MotionFriction.belowCutoff((float) motion.x) ? Math.copySign(0D, motion.x) : motion.x,
                motion.y, MotionFriction.belowCutoff((float) motion.z) ? Math.copySign(0D, motion.z) : motion.z);
    }

    /**
     * Native slow falling lowers gravity only while the player already moves down. From rest, the first tick keeps
     * full gravity; Java also lowers it at zero vertical motion.
     */
    public static double effectiveGravity(final double motionY, final double baseGravity, final double javaGravity) {
        return motionY == 0D ? baseGravity : javaGravity;
    }

    public static float afterGravity(final double motionY, final double gravity) {
        // ApplyGravity stores float motion before the separate drag system reads it.
        return (float) motionY - (float) gravity;
    }

    public static float afterVerticalDrag(final double motionY, final float friction) {
        return (float) motionY * friction;
    }
}
