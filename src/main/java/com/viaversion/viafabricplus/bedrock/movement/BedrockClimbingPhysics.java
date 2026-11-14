/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.movement;

import com.viaversion.viafabricplus.bedrock.input.BedrockInputPermissions;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.level.block.Blocks;

/** Target 1.26.60.5 climbing stages, before collision and after ordinary gravity. */
public final class BedrockClimbingPhysics {

    private static final float CLIMB_SPEED = 0.2F;

    private BedrockClimbingPhysics() {
    }

    public static boolean applies(final LocalPlayer player) {
        if (!BedrockInputPermissions.isBedrockConnection() || player.getAbilities().flying
                || player.isSpectator() || player.isFallFlying() || player.isSwimming()
                || player.isInWater() || player.isInLava() || !player.onClimbable()) {
            return false;
        }
        final var state = player.getInBlockState();
        return state.is(Blocks.LADDER) || state.is(Blocks.VINE)
                || state.is(Blocks.TWISTING_VINES) || state.is(Blocks.TWISTING_VINES_PLANT)
                || state.is(Blocks.WEEPING_VINES) || state.is(Blocks.WEEPING_VINES_PLANT);
    }

    public static double beforeMovement(final double verticalMotion, final boolean jumping, final boolean sneaking) {
        if (jumping) {
            return CLIMB_SPEED;
        }
        return sneaking && verticalMotion < 0 ? 0 : Math.max(verticalMotion, -CLIMB_SPEED);
    }

    public static double afterGravity(final double verticalMotion, final boolean horizontalCollision) {
        return horizontalCollision ? CLIMB_SPEED : verticalMotion;
    }

}
