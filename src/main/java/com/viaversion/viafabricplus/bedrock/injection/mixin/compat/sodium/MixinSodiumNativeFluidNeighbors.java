/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.injection.mixin.compat.sodium;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import com.viaversion.viafabricplus.bedrock.render.BedrockFluidRendering;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.material.FluidState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

@Pseudo
@Mixin(targets = "net.caffeinemc.mods.sodium.client.render.chunk.compile.pipeline.DefaultFluidRenderer", remap = false)
public abstract class MixinSodiumNativeFluidNeighbors {
    @ModifyExpressionValue(method = "isFullBlockFluidSideVisible", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/block/state/BlockState;getFluidState()Lnet/minecraft/world/level/material/FluidState;"))
    private FluidState nativeNeighbor(final FluidState original,
                                      @Local(argsOnly = true) final BlockGetter level,
                                      @Local(argsOnly = true) final BlockPos position,
                                      @Local(argsOnly = true) final Direction direction) {
        return BedrockFluidRendering.fluid(level, position.getX() + direction.getStepX(), position.getY() + direction.getStepY(), position.getZ() + direction.getStepZ(), original);
    }

    @ModifyExpressionValue(method = "sampleFluidHeight(Lnet/minecraft/client/renderer/block/BlockAndTintGetter;Lnet/minecraft/world/level/material/Fluid;Lnet/minecraft/core/BlockPos;)F",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/block/state/BlockState;getFluidState()Lnet/minecraft/world/level/material/FluidState;"))
    private FluidState nativeHeight(final FluidState original,
                                    @Local(argsOnly = true) final BlockAndTintGetter level,
                                    @Local(argsOnly = true) final BlockPos position) {
        return BedrockFluidRendering.fluid(level, position, original);
    }

    @ModifyExpressionValue(method = "visitExposureNeighbor", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/block/state/BlockState;getFluidState()Lnet/minecraft/world/level/material/FluidState;", ordinal = 0))
    private FluidState nativeAboveExposure(final FluidState original,
                                           @Local(argsOnly = true) final BlockAndTintGetter level,
                                           @Local(argsOnly = true) final BlockPos position,
                                           @Local(argsOnly = true, ordinal = 0) final int x,
                                           @Local(argsOnly = true, ordinal = 1) final int z) {
        return BedrockFluidRendering.fluid(level, position.getX() + x, position.getY() + 1, position.getZ() + z, original);
    }

    @ModifyExpressionValue(method = "visitExposureNeighbor", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/block/state/BlockState;getFluidState()Lnet/minecraft/world/level/material/FluidState;", ordinal = 1))
    private FluidState nativeExposure(final FluidState original,
                                      @Local(argsOnly = true) final BlockAndTintGetter level,
                                      @Local(argsOnly = true) final BlockPos position,
                                      @Local(argsOnly = true, ordinal = 0) final int x,
                                      @Local(argsOnly = true, ordinal = 1) final int z) {
        return BedrockFluidRendering.fluid(level, position.getX() + x, position.getY(), position.getZ() + z, original);
    }

}
