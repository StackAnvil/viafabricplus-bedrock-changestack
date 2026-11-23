/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.input;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.equine.AbstractHorse;
import net.minecraft.world.entity.animal.equine.Donkey;
import net.minecraft.world.entity.animal.equine.Horse;
import net.minecraft.world.entity.animal.equine.Mule;
import net.minecraft.world.entity.animal.equine.SkeletonHorse;
import net.minecraft.world.entity.animal.equine.ZombieHorse;

/** Native ridden movement for a horse that the local player controls as a client-predicted Bedrock vehicle. */
public final class BedrockHorseMovement {
    static final float JUMP_REDUCED_STEP = 0.5625F;
    static final float RIDDEN_STEP = 1.0625F;

    private BedrockHorseMovement() {}

    public static boolean applies(final AbstractHorse horse) {
        return isNativeHorse(horse) && BedrockVehiclePredictions.predicts(horse);
    }

    static boolean isNativeHorse(final AbstractHorse horse) {
        return horse instanceof Horse || horse instanceof Donkey || horse instanceof Mule
                || horse instanceof SkeletonHorse || horse instanceof ZombieHorse;
    }

    /** The ridden step height, limited on blocks that also reduce the native jump factor. */
    public static float maxUpStep(final AbstractHorse horse) {
        return blockJumpFactor(horse) < 1F ? JUMP_REDUCED_STEP : RIDDEN_STEP;
    }

    /** The ridden jump velocity; native applies the block jump factor to the jump boost as well. */
    public static float jumpPower(final AbstractHorse horse, final float scale) {
        final float factor = blockJumpFactor(horse);
        return (float) horse.getAttributeValue(Attributes.JUMP_STRENGTH) * scale * factor + horse.getJumpBoostPower() * factor;
    }

    /** Whether native keeps counting this vehicle's jump charge from the cooldown when jump is pressed again. */
    public static boolean chargesFromCooldown(final Entity vehicle) {
        return vehicle instanceof AbstractHorse horse && applies(horse);
    }

    private static float blockJumpFactor(final AbstractHorse horse) {
        final var level = horse.level();
        final float here = level.getBlockState(horse.blockPosition()).getBlock().getJumpFactor();
        final float below = level.getBlockState(horse.getBlockPosBelowThatAffectsMyMovement()).getBlock().getJumpFactor();
        return here == 1F ? below : here;
    }

    /** Move the horse yaw part of the way toward the rider yaw, as native ground rotation does each tick. */
    public static float easeYaw(final float horseYaw, final float riderYaw) {
        final float difference = wrapDegrees(riderYaw - horseYaw);
        final float rate = Math.max((45F - Math.min(Math.abs(difference), 45F)) / 90F, 0.18F) * 0.7F;
        return wrapDegrees(difference * rate + horseYaw);
    }

    private static float wrapDegrees(final float degrees) {
        float wrapped = (degrees + 180F) % 360F;
        if (wrapped < 0F) wrapped += 360F;
        return wrapped - 180F;
    }
}
