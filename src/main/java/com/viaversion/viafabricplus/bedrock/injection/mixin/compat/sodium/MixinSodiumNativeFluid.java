/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.injection.mixin.compat.sodium;

import com.viaversion.viafabricplus.bedrock.appearance.BedrockNativeBlocks;
import com.viaversion.viafabricplus.bedrock.injection.access.IBedrockNativeFluidView;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.material.FluidState;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "net.caffeinemc.mods.sodium.client.world.LevelSlice", remap = false)
public abstract class MixinSodiumNativeFluid implements IBedrockNativeFluidView {
    @Shadow @Final private ClientLevel level;

    @Inject(method = "getFluidState(Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/level/material/FluidState;", at = @At("HEAD"), cancellable = true)
    private void nativeFluid(final BlockPos position, final CallbackInfoReturnable<FluidState> cir) {
        final var fluid = this.viaFabricPlusBedrock$fluidState(position.getX(), position.getY(), position.getZ());
        if (fluid != null) cir.setReturnValue(fluid);
    }

    @Override
    public FluidState viaFabricPlusBedrock$fluidState(final int x, final int y, final int z) {
        return BedrockNativeBlocks.fluidState(this.level, x, y, z);
    }
}
