/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.injection.mixin.features.render;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.viaversion.viafabricplus.bedrock.render.light.BedrockTerrainLight;
import com.viaversion.viafabricplus.bedrock.render.light.BedrockWaterSurface;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.block.FluidRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(FluidRenderer.class)
public abstract class MixinBedrockWaterSurface {
    private static final String ADD_FACE = "Lnet/minecraft/client/renderer/block/FluidRenderer;addFace(Lcom/mojang/blaze3d/vertex/VertexConsumer;FFFFFFFFFFFFFFFFFFFFIIZ)V";

    @WrapOperation(method = "tesselate", at = @At(value = "INVOKE", target = ADD_FACE, ordinal = 0))
    private void nativeTopFace(final FluidRenderer renderer, final VertexConsumer builder,
                               final float x0, final float y0, final float z0, final float u0, final float v0,
                               final float x1, final float y1, final float z1, final float u1, final float v1,
                               final float x2, final float y2, final float z2, final float u2, final float v2,
                               final float x3, final float y3, final float z3, final float u3, final float v3,
                               final int color, final int lightCoords, final boolean addBackFace, final Operation<Void> original,
                               @Local(argsOnly = true) final BlockAndTintGetter level, @Local(argsOnly = true) final BlockPos position,
                               @Local(argsOnly = true) final FluidState fluid) {
        if (!BedrockTerrainLight.active() || !fluid.is(FluidTags.WATER)) {
            original.call(renderer, builder, x0, y0, z0, u0, v0, x1, y1, z1, u1, v1, x2, y2, z2, u2, v2, x3, y3, z3, u3, v3, color, lightCoords, addBackFace);
            return;
        }
        final Vec3 flow = fluid.getFlow(level, position);
        final int nativeColor = BedrockWaterSurface.color(color, flow.x == 0.0 && flow.z == 0.0);
        // Java emits the corners in the order (0, 0), (0, 1), (1, 1), (1, 0) of the block's x and z.
        final int light0 = this.bedrock$topLight(level, position, 0, 0);
        final int light1 = this.bedrock$topLight(level, position, 0, 1);
        final int light2 = this.bedrock$topLight(level, position, 1, 1);
        final int light3 = this.bedrock$topLight(level, position, 1, 0);
        bedrock$vertex(builder, x0, y0, z0, nativeColor, u0, v0, light0);
        bedrock$vertex(builder, x1, y1, z1, nativeColor, u1, v1, light1);
        bedrock$vertex(builder, x2, y2, z2, nativeColor, u2, v2, light2);
        bedrock$vertex(builder, x3, y3, z3, nativeColor, u3, v3, light3);
        if (addBackFace) {
            bedrock$vertex(builder, x0, y0, z0, nativeColor, u0, v0, light0);
            bedrock$vertex(builder, x3, y3, z3, nativeColor, u3, v3, light3);
            bedrock$vertex(builder, x2, y2, z2, nativeColor, u2, v2, light2);
            bedrock$vertex(builder, x1, y1, z1, nativeColor, u1, v1, light1);
        }
    }

    @WrapOperation(method = "tesselate", at = @At(value = "INVOKE", target = ADD_FACE, ordinal = 1))
    private void nativeBottomColor(final FluidRenderer renderer, final VertexConsumer builder,
                                   final float x0, final float y0, final float z0, final float u0, final float v0,
                                   final float x1, final float y1, final float z1, final float u1, final float v1,
                                   final float x2, final float y2, final float z2, final float u2, final float v2,
                                   final float x3, final float y3, final float z3, final float u3, final float v3,
                                   final int color, final int lightCoords, final boolean addBackFace, final Operation<Void> original,
                                   @Local(argsOnly = true) final FluidState fluid) {
        final int nativeColor = BedrockTerrainLight.active() && fluid.is(FluidTags.WATER) ? BedrockWaterSurface.color(color, true) : color;
        original.call(renderer, builder, x0, y0, z0, u0, v0, x1, y1, z1, u1, v1, x2, y2, z2, u2, v2, x3, y3, z3, u3, v3, nativeColor, lightCoords, addBackFace);
    }

    @WrapOperation(method = "tesselate", at = @At(value = "INVOKE", target = ADD_FACE, ordinal = 2))
    private void nativeSideColor(final FluidRenderer renderer, final VertexConsumer builder,
                                 final float x0, final float y0, final float z0, final float u0, final float v0,
                                 final float x1, final float y1, final float z1, final float u1, final float v1,
                                 final float x2, final float y2, final float z2, final float u2, final float v2,
                                 final float x3, final float y3, final float z3, final float u3, final float v3,
                                 final int color, final int lightCoords, final boolean addBackFace, final Operation<Void> original,
                                 @Local(argsOnly = true) final FluidState fluid) {
        final int nativeColor = BedrockTerrainLight.active() && fluid.is(FluidTags.WATER) ? BedrockWaterSurface.color(color, false) : color;
        original.call(renderer, builder, x0, y0, z0, u0, v0, x1, y1, z1, u1, v1, x2, y2, z2, u2, v2, x3, y3, z3, u3, v3, nativeColor, lightCoords, addBackFace);
    }

    private int bedrock$topLight(final BlockAndTintGetter level, final BlockPos position, final int cornerX, final int cornerZ) {
        final BlockPos.MutableBlockPos cell = new BlockPos.MutableBlockPos();
        final int[] cells = new int[4];
        for (int i = 0; i < 4; i++) {
            cell.set(position.getX() + cornerX - 1 + (i & 1), position.getY() + 1, position.getZ() + cornerZ - 1 + (i >> 1));
            cells[i] = LightCoordsUtil.getLightCoords(level, cell);
        }
        return BedrockWaterSurface.topVertexLight(cells[0], cells[1], cells[2], cells[3]);
    }

    private static void bedrock$vertex(final VertexConsumer builder, final float x, final float y, final float z, final int color,
                                       final float u, final float v, final int lightCoords) {
        builder.addVertex(x, y, z, color, u, v, OverlayTexture.NO_OVERLAY, lightCoords, 0.0F, 1.0F, 0.0F);
    }
}
