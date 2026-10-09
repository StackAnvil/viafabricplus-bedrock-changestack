/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.injection.mixin.features.block;

import com.viaversion.viafabricplus.bedrock.input.BedrockInputPermissions;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.piston.PistonMovingBlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PistonMovingBlockEntity.class)
public abstract class MixinBedrockPistonMovingBlockEntity {
    @Inject(method = {"moveCollidedEntities", "moveStuckEntities"}, at = @At("HEAD"), cancellable = true)
    private static void keepNativeActorMotion(final Level level, final BlockPos position, final float progress,
                                             final PistonMovingBlockEntity piston, final CallbackInfo ci) {
        // The translated entity animates the block. Bedrock supplies actor motion
        // separately, so Java's piston physics must not apply a second push.
        if (level.isClientSide() && BedrockInputPermissions.isBedrockConnection()) {
            ci.cancel();
        }
    }
}
