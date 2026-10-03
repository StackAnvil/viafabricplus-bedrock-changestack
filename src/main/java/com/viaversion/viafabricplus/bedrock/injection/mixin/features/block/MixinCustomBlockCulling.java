/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.injection.mixin.features.block;

import com.viaversion.viafabricplus.bedrock.block.BedrockCullingRules;
import com.viaversion.viafabricplus.bedrock.block.BedrockCustomCulling;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.block.BlockQuadOutput;
import net.minecraft.client.renderer.block.ModelBlockRenderer;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ModelBlockRenderer.class)
public abstract class MixinCustomBlockCulling {
    @Shadow @Final private boolean cull;

    @Inject(method = "putQuadWithTint", at = @At("HEAD"), cancellable = true)
    private void nativeTerrainCulling(final BlockQuadOutput output, final float x, final float y, final float z,
                                     final BlockAndTintGetter level, final BlockState state, final BlockPos pos,
                                     final BakedQuad quad, final CallbackInfo ci) {
        final var rules = ((BedrockCullingRules) (Object) quad).viaFabricPlusBedrock$cullingRules();
        if (this.cull && !rules.isEmpty() && !BedrockCustomCulling.visible(level, pos, state, rules)) ci.cancel();
    }
}
