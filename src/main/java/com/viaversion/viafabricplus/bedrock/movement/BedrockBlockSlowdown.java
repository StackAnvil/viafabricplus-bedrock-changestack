/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.movement;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;

/** Native block slowdowns of a walking local player. */
public final class BedrockBlockSlowdown {
    /**
     * Native soul sand scales the ground input impulse and keeps the motion it already has. From rest, 1.26.60.5 moves
     * 0.0533110 blocks in the first tick where stone gives 0.098, and coasts with the plain 0.546 ground friction after
     * a release. The factor reproduces paired runs with no effect, Speed II and Slowness II in every tick.
     */
    public static final float SOUL_SAND_GROUND_SPEED = 0.543991F;
    private static final double BELOW_FEET = 0.500001D;
    private static final double INSIDE_DEFLATION = 1.0E-5F;

    private BedrockBlockSlowdown() {
    }

    /** Applies the soul sand factor to the ground impulse. Air ticks and Soul Speed boots keep the full impulse. */
    public static float groundSpeed(final float speed, final boolean onGround, final boolean soulSandBelow, final boolean soulSpeed) {
        return onGround && soulSandBelow && !soulSpeed ? speed * SOUL_SAND_GROUND_SPEED : speed;
    }

    public static float groundSpeed(final LocalPlayer player, final float speed) {
        if (!player.onGround()) {
            return speed;
        }
        // Native samples the block under the player's center. Java's supporting block would keep the stone a player
        // still stands on at a soul sand edge for one more tick.
        final BlockPos below = BlockPos.containing(player.getX(), player.getY() - BELOW_FEET, player.getZ());
        final boolean soulSand = player.level().getBlockState(below).is(Blocks.SOUL_SAND);
        if (!soulSand) {
            return speed;
        }
        final var enchantment = player.level().registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.SOUL_SPEED);
        final boolean soulSpeed = EnchantmentHelper.getItemEnchantmentLevel(enchantment, player.getItemBySlot(EquipmentSlot.FEET)) > 0;
        return groundSpeed(speed, true, true, soulSpeed);
    }

    /**
     * Native sticks a player in cobweb, sweet berry bush and powder snow only while its box after the move overlaps the
     * block. Java also checks the swept path and so keeps the player stuck one tick after leaving the block. For powder
     * snow, Java additionally requires the block at the player's feet position and so sticks one tick late on entry.
     */
    public static boolean touches(final AABB box, final BlockPos pos) {
        return box.deflate(INSIDE_DEFLATION).intersects(new AABB(pos));
    }
}
