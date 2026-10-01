/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/florianreuth/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.injection.mixin.features.block;

import com.viaversion.viafabricplus.bedrock.block.BedrockCustomBlocks;
import net.minecraft.client.color.block.BlockColors;
import net.minecraft.client.color.block.BlockTintSource;
import net.minecraft.client.color.block.BlockTintSources;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;

@Mixin(BlockColors.class)
public abstract class MixinBlockColors {

    @Unique
    private static final List<BlockTintSource> viaFabricPlusBedrock$untinted = List.of(BlockTintSources.constant(-1));

    @Inject(method = "getTintSources", at = @At("HEAD"), cancellable = true)
    private void preserveCarrierColors(final BlockState state, final CallbackInfoReturnable<List<BlockTintSource>> cir) {
        if (BedrockCustomBlocks.current(state) != null) {
            cir.setReturnValue(viaFabricPlusBedrock$untinted);
        }
    }

}
