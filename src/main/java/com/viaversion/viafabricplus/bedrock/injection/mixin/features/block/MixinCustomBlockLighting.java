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
import com.mojang.blaze3d.vertex.QuadInstance;
import com.viaversion.viafabricplus.bedrock.block.BedrockBlockFace;
import com.viaversion.viafabricplus.bedrock.block.BedrockCustomBlocks;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.block.BlockModelLighter;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.ARGB;
import net.minecraft.world.level.block.state.BlockState;
import org.joml.Vector3fc;
import net.raphimc.viabedrock.api.model.CustomBlockLighting;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(BlockModelLighter.class)
public abstract class MixinCustomBlockLighting {

    @Shadow
    public abstract void prepareQuadAmbientOcclusion(BlockAndTintGetter level, BlockState state, BlockPos pos, BakedQuad quad, QuadInstance instance);

    @Inject(method = "prepareQuadFlat", at = @At("HEAD"), cancellable = true)
    private void nativeUnoccludedCorners(final BlockAndTintGetter level, final BlockState state, final BlockPos pos,
                                         final int lightCoords, final BakedQuad quad, final QuadInstance instance, final CallbackInfo ci) {
        final CustomBlockLighting lighting = lighting(state, quad);
        if (lighting != null && lighting.ambientOcclusion() == 0F) {
            // Zero strength removes ambient attenuation, not native corner light sampling.
            this.prepareQuadAmbientOcclusion(level, state, pos, quad, instance);
            ci.cancel();
        }
    }

    @WrapOperation(method = "prepareQuadAmbientOcclusion", at = @At(value = "INVOKE", target = "Lnet/minecraft/util/LightCoordsUtil;smoothBlend(IIII)I"))
    private int nativeCornerLight(final int first, final int second, final int third, final int fourth,
                                  final Operation<Integer> original, @Local(argsOnly = true) final BlockState state,
                                  @Local(argsOnly = true) final BakedQuad quad) {
        return lighting(state, quad) == null ? original.call(first, second, third, fourth)
            : CustomBlockLighting.maximumLight(first, second, third, fourth);
    }

    // Native cuboids interpolate ambient color, but retain each vertex's corner light.
    @ModifyExpressionValue(method = "prepareQuadAmbientOcclusion", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/util/LightCoordsUtil;smoothWeightedBlend(IIIIFFFF)I", ordinal = 0), require = 1, allow = 1)
    private int nativePartialLight1(final int original, @Local(index = 62) final int corner,
                                    @Local(argsOnly = true) final BlockState state, @Local(argsOnly = true) final BakedQuad quad) {
        return lighting(state, quad) == null ? original : corner;
    }

    @ModifyExpressionValue(method = "prepareQuadAmbientOcclusion", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/util/LightCoordsUtil;smoothWeightedBlend(IIIIFFFF)I", ordinal = 1), require = 1, allow = 1)
    private int nativePartialLight2(final int original, @Local(index = 63) final int corner,
                                    @Local(argsOnly = true) final BlockState state, @Local(argsOnly = true) final BakedQuad quad) {
        return lighting(state, quad) == null ? original : corner;
    }

    @ModifyExpressionValue(method = "prepareQuadAmbientOcclusion", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/util/LightCoordsUtil;smoothWeightedBlend(IIIIFFFF)I", ordinal = 2), require = 1, allow = 1)
    private int nativePartialLight3(final int original, @Local(index = 64) final int corner,
                                    @Local(argsOnly = true) final BlockState state, @Local(argsOnly = true) final BakedQuad quad) {
        return lighting(state, quad) == null ? original : corner;
    }

    @ModifyExpressionValue(method = "prepareQuadAmbientOcclusion", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/util/LightCoordsUtil;smoothWeightedBlend(IIIIFFFF)I", ordinal = 3), require = 1, allow = 1)
    private int nativePartialLight4(final int original, @Local(index = 65) final int corner,
                                    @Local(argsOnly = true) final BlockState state, @Local(argsOnly = true) final BakedQuad quad) {
        return lighting(state, quad) == null ? original : corner;
    }

    @WrapOperation(method = "prepareQuadAmbientOcclusion", at = @At(value = "INVOKE",
        target = "Lcom/mojang/blaze3d/vertex/QuadInstance;setColor(II)V"), require = 8, allow = 8)
    private void nativeInterpolatedColor(final QuadInstance instance, final int vertexIndex, final int color,
                                         final Operation<Void> original, @Local(argsOnly = true) final BlockState state,
                                         @Local(argsOnly = true) final BakedQuad quad,
                                         @Local(index = 42) final float first, @Local(index = 43) final float second,
                                         @Local(index = 44) final float third, @Local(index = 45) final float fourth) {
        if (lighting(state, quad) == null) {
            original.call(instance, vertexIndex, color);
            return;
        }
        final Vector3fc vertex = quad.position(vertexIndex);
        // Java's corner order follows its adjacency table. Native faces group the X or Z axis first.
        final float ambient = switch (quad.direction()) {
            case DOWN -> CustomBlockLighting.interpolate(second, third, first, fourth, vertex.x(), vertex.z());
            case UP -> CustomBlockLighting.interpolate(third, second, fourth, first, vertex.x(), vertex.z());
            case NORTH -> CustomBlockLighting.interpolate(fourth, third, first, second, vertex.x(), vertex.y());
            case SOUTH -> CustomBlockLighting.interpolate(second, third, first, fourth, vertex.x(), vertex.y());
            case WEST -> CustomBlockLighting.interpolate(third, fourth, second, first, vertex.z(), vertex.y());
            case EAST -> CustomBlockLighting.interpolate(second, first, third, fourth, vertex.z(), vertex.y());
        };
        original.call(instance, vertexIndex, ARGB.gray(Math.clamp(ambient, 0F, 1F)));
    }

    // These four corner averages occur in both the full-face and partial-face paths.
    // Shade each corner before Java interpolates it across the face.
    @ModifyVariable(method = "prepareQuadAmbientOcclusion", at = @At("STORE"), index = 42, require = 2, allow = 2)
    private float nativeCornerShade1(final float ambient, @Local(argsOnly = true) final BlockAndTintGetter level,
                                     @Local(argsOnly = true) final BlockState state, @Local(argsOnly = true) final BakedQuad quad) {
        return shadeCorner(ambient, level, state, quad);
    }

    @ModifyVariable(method = "prepareQuadAmbientOcclusion", at = @At("STORE"), index = 43, require = 2, allow = 2)
    private float nativeCornerShade2(final float ambient, @Local(argsOnly = true) final BlockAndTintGetter level,
                                     @Local(argsOnly = true) final BlockState state, @Local(argsOnly = true) final BakedQuad quad) {
        return shadeCorner(ambient, level, state, quad);
    }

    @ModifyVariable(method = "prepareQuadAmbientOcclusion", at = @At("STORE"), index = 44, require = 2, allow = 2)
    private float nativeCornerShade3(final float ambient, @Local(argsOnly = true) final BlockAndTintGetter level,
                                     @Local(argsOnly = true) final BlockState state, @Local(argsOnly = true) final BakedQuad quad) {
        return shadeCorner(ambient, level, state, quad);
    }

    @ModifyVariable(method = "prepareQuadAmbientOcclusion", at = @At("STORE"), index = 45, require = 2, allow = 2)
    private float nativeCornerShade4(final float ambient, @Local(argsOnly = true) final BlockAndTintGetter level,
                                     @Local(argsOnly = true) final BlockState state, @Local(argsOnly = true) final BakedQuad quad) {
        return shadeCorner(ambient, level, state, quad);
    }

    @Unique
    private static float shadeCorner(final float ambient, final BlockAndTintGetter level,
                                     final BlockState state, final BakedQuad quad) {
        final CustomBlockLighting lighting = lighting(state, quad);
        if (lighting == null) return ambient;
        final Direction direction = quad.materialInfo().shadeDirectionOverride();
        return lighting.shade(ambient, level.cardinalLighting().byFace(direction == null ? quad.direction() : direction));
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
