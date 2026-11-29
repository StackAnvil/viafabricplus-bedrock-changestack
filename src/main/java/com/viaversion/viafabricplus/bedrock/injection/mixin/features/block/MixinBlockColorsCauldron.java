/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.injection.mixin.features.block;

import com.viaversion.viafabricplus.bedrock.block.BedrockCauldronLiquids;
import net.minecraft.client.color.block.BlockColors;
import net.minecraft.client.color.block.BlockTintSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;

@Mixin(BlockColors.class)
public abstract class MixinBlockColorsCauldron {

    @Inject(method = "getTintSources", at = @At("RETURN"), cancellable = true)
    private void colorNativeCauldronLiquids(final BlockState state, final CallbackInfoReturnable<List<BlockTintSource>> cir) {
        if (state.is(Blocks.WATER_CAULDRON)) {
            cir.setReturnValue(BedrockCauldronLiquids.tint(cir.getReturnValue()));
        }
    }

}
