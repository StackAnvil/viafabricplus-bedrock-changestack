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
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.block.BlockModelLighter;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.ARGB;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.state.BlockState;
import net.raphimc.viabedrock.api.model.CustomBlockCulling;
import net.raphimc.viabedrock.api.model.CustomBlockFaceLighting;
import net.raphimc.viabedrock.api.model.CustomBlockLighting;
import org.joml.Vector3fc;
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
        final var direction = CustomBlockCulling.Direction.values()[quad.direction().ordinal()];
        final int innerAxis = direction.axis() == 0 ? 2 : 0;
        final int outerAxis = direction.axis() == 1 ? 2 : 1;
        float minInner = Float.POSITIVE_INFINITY, maxInner = Float.NEGATIVE_INFINITY;
        float minOuter = Float.POSITIVE_INFINITY, maxOuter = Float.NEGATIVE_INFINITY;
        float bound = direction.positive() ? Float.NEGATIVE_INFINITY : Float.POSITIVE_INFINITY;
        for (int i = 0; i < 4; i++) {
            final Vector3fc vertex = quad.position(i);
            minInner = Math.min(minInner, vertex.get(innerAxis));
            maxInner = Math.max(maxInner, vertex.get(innerAxis));
            minOuter = Math.min(minOuter, vertex.get(outerAxis));
            maxOuter = Math.max(maxOuter, vertex.get(outerAxis));
            bound = direction.positive() ? Math.max(bound, vertex.get(direction.axis())) : Math.min(bound, vertex.get(direction.axis()));
        }
        final Direction shadeDirection = quad.materialInfo().shadeDirectionOverride();
        final BlockPos.MutableBlockPos samplePos = new BlockPos.MutableBlockPos();
        final var face = CustomBlockFaceLighting.sample(direction, CustomBlockFaceLighting.outerPlane(direction, bound), state.isSolidRender(),
                nativeLight(level, state, pos), material, level.cardinalLighting().byFace(shadeDirection == null ? quad.direction() : shadeDirection),
                (x, y, z) -> {
                    samplePos.setWithOffset(pos, x, y, z);
                    final BlockState sample = level.getBlockState(samplePos);
                    return new CustomBlockFaceLighting.Sample(nativeLight(level, sample, samplePos), sample.getShadeBrightness(level, samplePos), sample.isSolidRender());
                });
        final float middleInner = (minInner + maxInner) * 0.5F, middleOuter = (minOuter + maxOuter) * 0.5F;
        for (int i = 0; i < 4; i++) {
            final Vector3fc vertex = quad.position(i);
            final float inner = vertex.get(innerAxis), outer = vertex.get(outerAxis);
            instance.setLightCoords(i, face.corner(inner > middleInner, outer > middleOuter).light());
            instance.setColor(i, ARGB.gray(Math.clamp(face.shade(inner, outer), 0F, 1F)));
        }
    }

    @Unique
    private static int nativeLight(final BlockAndTintGetter level, final BlockState state, final BlockPos pos) {
        return CustomBlockFaceLighting.withBlockEmission(LightCoordsUtil.pack(level.getBrightness(LightLayer.BLOCK, pos),
                level.getBrightness(LightLayer.SKY, pos)), state.getLightEmission());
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
