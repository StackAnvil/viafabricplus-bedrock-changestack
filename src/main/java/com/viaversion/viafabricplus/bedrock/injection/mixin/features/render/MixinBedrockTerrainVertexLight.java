/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.injection.mixin.features.render;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.viaversion.viafabricplus.bedrock.render.light.BedrockTerrainLight;
import net.minecraft.client.renderer.block.BlockModelLighter;
import net.minecraft.util.LightCoordsUtil;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(BlockModelLighter.class)
public abstract class MixinBedrockTerrainVertexLight {
    @WrapOperation(method = "prepareQuadAmbientOcclusion", at = @At(value = "INVOKE", target = "Lnet/minecraft/util/LightCoordsUtil;smoothBlend(IIII)I"))
    private int nativeVertexLight(final int first, final int second, final int corner, final int center, final Operation<Integer> original) {
        if (!BedrockTerrainLight.active()) return original.call(first, second, corner, center);
        return BedrockTerrainLight.vertexLight(first, second, corner, center);
    }
}
