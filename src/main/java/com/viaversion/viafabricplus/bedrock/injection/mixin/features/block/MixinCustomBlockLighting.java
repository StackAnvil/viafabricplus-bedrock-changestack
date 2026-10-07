/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/florianreuth/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.injection.mixin.features.block;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.vertex.QuadInstance;
import com.viaversion.viafabricplus.bedrock.block.BedrockBlockFace;
import com.viaversion.viafabricplus.bedrock.block.BedrockCustomBlocks;
import com.viaversion.viafabricplus.bedrock.block.BedrockTerrainLighting;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.block.BlockModelLighter;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.core.BlockPos;
import net.minecraft.util.ARGB;
import net.minecraft.world.level.block.state.BlockState;
import net.raphimc.viabedrock.api.model.CustomBlockLighting;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(BlockModelLighter.class)
public abstract class MixinCustomBlockLighting {

    @Inject(method = "prepareQuadAmbientOcclusion", at = @At("HEAD"), cancellable = true)
    private void nativeAmbientCorners(final BlockAndTintGetter level, final BlockState state, final BlockPos pos,
                                       final BakedQuad quad, final QuadInstance instance, final CallbackInfo ci) {
        final CustomBlockLighting material = lighting(state, quad);
        if (material != null) {
            prepareNativeFace(level, state, pos, quad, instance, material);
            ci.cancel();
        }
    }

    @Inject(method = "prepareQuadFlat", at = @At("HEAD"), cancellable = true)
    private void nativeUnoccludedCorners(final BlockAndTintGetter level, final BlockState state, final BlockPos pos,
                                         final int lightCoords, final BakedQuad quad, final QuadInstance instance, final CallbackInfo ci) {
        final CustomBlockLighting material = lighting(state, quad);
        if (material != null && material.ambientOcclusion() == 0F) {
            // Zero strength removes ambient attenuation, not native corner light sampling.
            prepareNativeFace(level, state, pos, quad, instance, material);
            ci.cancel();
        }
    }

    @Unique
    private static void prepareNativeFace(final BlockAndTintGetter level, final BlockState state, final BlockPos pos,
                                          final BakedQuad quad, final QuadInstance instance, final CustomBlockLighting material) {
        BedrockTerrainLighting.prepare(level, state, pos, material, quad.direction(), quad.materialInfo().shadeDirectionOverride(),
                (vertex, axis) -> quad.position(vertex).get(axis), (vertex, light, shade) -> {
                    instance.setLightCoords(vertex, light);
                    instance.setColor(vertex, ARGB.gray(shade));
                });
    }

    @ModifyExpressionValue(method = "prepareQuadFlat", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/client/renderer/block/BlockModelLighter;getDirectionalBrightness(Lnet/minecraft/world/level/CardinalLighting;Lnet/minecraft/client/resources/model/geometry/BakedQuad;Lnet/minecraft/core/Direction;)F"))
    private float nativeFlatDimming(final float original, @Local(argsOnly = true) final BlockState state,
                                    @Local(argsOnly = true) final BakedQuad quad) {
        final CustomBlockLighting material = lighting(state, quad);
        return material == null ? original : material.shade(1F, original);
    }

    @Unique
    private static CustomBlockLighting lighting(final BlockState state, final BakedQuad quad) {
        return BedrockCustomBlocks.current(state) == null ? null : ((BedrockBlockFace) (Object) quad).viaFabricPlusBedrock$lighting();
    }

}
