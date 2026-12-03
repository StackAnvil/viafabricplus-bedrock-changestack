/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.injection.mixin.features.movement;

import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import com.llamalad7.mixinextras.sugar.Local;
import com.viaversion.viafabricplus.bedrock.movement.BedrockBlockSlowdown;
import com.viaversion.viafabricplus.bedrock.movement.BedrockGroundState;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.PowderSnowBlock;
import net.minecraft.world.level.block.SweetBerryBushBlock;
import net.minecraft.world.level.block.WebBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin({WebBlock.class, SweetBerryBushBlock.class, PowderSnowBlock.class})
public abstract class MixinStuckInBlock {

    @WrapWithCondition(method = "entityInside", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;makeStuckInBlock(Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/world/phys/Vec3;)V"), require = 1, allow = 1)
    private boolean stickOnlyWhileTheMovedBoxOverlaps(final Entity entity, final BlockState state, final Vec3 multiplier,
                                                      @Local(argsOnly = true) final BlockPos pos) {
        return !(entity instanceof LocalPlayer player && BedrockGroundState.applies(player))
                || BedrockBlockSlowdown.touches(entity.getBoundingBox(), pos);
    }
}
