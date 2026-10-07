/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/florianreuth/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.injection.mixin.features.block;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.viaversion.viafabricplus.bedrock.block.BedrockBlockFace;
import com.viaversion.viafabricplus.bedrock.block.BedrockCustomBlocks;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.block.BlockModelLighter;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.core.Direction;
import net.minecraft.util.ARGB;
import net.minecraft.world.level.block.state.BlockState;
import net.raphimc.viabedrock.api.model.CustomBlockLighting;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(BlockModelLighter.class)
public abstract class MixinCustomBlockLighting {

    @WrapOperation(method = "prepareQuadAmbientOcclusion", at = @At(value = "INVOKE", target = "Lnet/minecraft/util/LightCoordsUtil;smoothBlend(IIII)I"))
    private int nativeCornerLight(final int first, final int second, final int third, final int fourth,
                                  final Operation<Integer> original, @Local(argsOnly = true) final BlockState state,
                                  @Local(argsOnly = true) final BakedQuad quad) {
        return lighting(state, quad) == null ? original.call(first, second, third, fourth)
            : CustomBlockLighting.maximumLight(first, second, third, fourth);
    }

    @WrapOperation(method = "prepareQuadAmbientOcclusion", at = @At(value = "INVOKE", target = "Lnet/minecraft/util/ARGB;gray(F)I"))
    private int nativeAmbientColor(final float ambient, final Operation<Integer> original,
                                   @Local(argsOnly = true) final BlockAndTintGetter level,
                                   @Local(argsOnly = true) final BlockState state,
                                   @Local(argsOnly = true) final BakedQuad quad) {
        final CustomBlockLighting lighting = lighting(state, quad);
        if (lighting == null) return original.call(ambient);
        final Direction direction = quad.materialInfo().shadeDirectionOverride();
        // Apply native material lighting before Java quantizes the vertex color.
        return ARGB.gray(lighting.shade(ambient, level.cardinalLighting().byFace(direction == null ? quad.direction() : direction)));
    }

    @ModifyExpressionValue(method = "prepareQuadAmbientOcclusion", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/client/renderer/block/BlockModelLighter;getDirectionalBrightness(Lnet/minecraft/world/level/CardinalLighting;Lnet/minecraft/client/resources/model/geometry/BakedQuad;Lnet/minecraft/core/Direction;)F"))
    private float nativeAmbientDimming(final float original, @Local(argsOnly = true) final BlockState state,
                                       @Local(argsOnly = true) final BakedQuad quad) {
        // The native exponent already includes dimming. Do not multiply it twice.
        return lighting(state, quad) == null ? original : 1F;
    }

    @ModifyExpressionValue(method = "prepareQuadFlat", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/client/renderer/block/BlockModelLighter;getDirectionalBrightness(Lnet/minecraft/world/level/CardinalLighting;Lnet/minecraft/client/resources/model/geometry/BakedQuad;Lnet/minecraft/core/Direction;)F"))
    private float nativeFlatDimming(final float original, @Local(argsOnly = true) final BlockState state,
                                    @Local(argsOnly = true) final BakedQuad quad) {
        final CustomBlockLighting lighting = lighting(state, quad);
        return lighting == null ? original : lighting.shade(1F, original);
    }

    @Unique
    private static CustomBlockLighting lighting(final BlockState state, final BakedQuad quad) {
        return BedrockCustomBlocks.current(state) == null ? null : ((BedrockBlockFace) (Object) quad).viaFabricPlusBedrock$lighting();
    }
}
