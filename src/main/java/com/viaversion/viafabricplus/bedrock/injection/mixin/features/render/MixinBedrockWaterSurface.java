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
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.block.FluidRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.ARGB;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.level.CardinalLighting;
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
        final boolean still = flow.x == 0.0 && flow.z == 0.0;
        // Java emits the corners in the order (0, 0), (0, 1), (1, 1), (1, 0) of the block's x and z.
        final float[][] vertices = {{x0, y0, z0, u0, v0}, {x1, y1, z1, u1, v1}, {x2, y2, z2, u2, v2}, {x3, y3, z3, u3, v3}};
        final int[] colors = new int[4];
        final int[] light = new int[4];
        for (int i = 0; i < 4; i++) {
            final int cornerX = i >> 1, cornerZ = i == 1 || i == 2 ? 1 : 0;
            colors[i] = BedrockWaterSurface.color(color, still, bedrock$transparency(position, cornerX, cornerZ, 1F));
            light[i] = this.bedrock$topLight(level, position, cornerX, cornerZ);
        }
        // Native draws the underside only when the block directly above does not hide the surface.
        bedrock$face(builder, vertices, colors, light, BedrockWaterSurface.drawsTopUnderside(level.getBlockState(position.above())));
    }

    @WrapOperation(method = "tesselate", at = @At(value = "INVOKE", target = ADD_FACE, ordinal = 1))
    private void nativeBottomFace(final FluidRenderer renderer, final VertexConsumer builder,
                                  final float x0, final float y0, final float z0, final float u0, final float v0,
                                  final float x1, final float y1, final float z1, final float u1, final float v1,
                                  final float x2, final float y2, final float z2, final float u2, final float v2,
                                  final float x3, final float y3, final float z3, final float u3, final float v3,
                                  final int color, final int lightCoords, final boolean addBackFace, final Operation<Void> original,
                                  @Local(argsOnly = true) final BlockAndTintGetter level, @Local(argsOnly = true) final BlockPos position,
                                  @Local(argsOnly = true) final FluidState fluid, @Local final CardinalLighting lighting) {
        if (!BedrockTerrainLight.active() || !fluid.is(FluidTags.WATER)) {
            original.call(renderer, builder, x0, y0, z0, u0, v0, x1, y1, z1, u1, v1, x2, y2, z2, u2, v2, x3, y3, z3, u3, v3, color, lightCoords, addBackFace);
            return;
        }
        // Java shades the tint by its down shade and lights the face by the brighter of the water and the cell below.
        final int tint = ARGB.scaleRGB(color, BedrockWaterSurface.BOTTOM_SHADE / lighting.down());
        final int light = LightCoordsUtil.getLightCoords(level, position.below());
        bedrock$sideOrBottom(builder, position, new float[][]{{x0, y0, z0, u0, v0}, {x1, y1, z1, u1, v1}, {x2, y2, z2, u2, v2}, {x3, y3, z3, u3, v3}},
            tint, true, 1F, light, addBackFace);
    }

    @WrapOperation(method = "tesselate", at = @At(value = "INVOKE", target = ADD_FACE, ordinal = 2))
    private void nativeSideFace(final FluidRenderer renderer, final VertexConsumer builder,
                                final float x0, final float y0, final float z0, final float u0, final float v0,
                                final float x1, final float y1, final float z1, final float u1, final float v1,
                                final float x2, final float y2, final float z2, final float u2, final float v2,
                                final float x3, final float y3, final float z3, final float u3, final float v3,
                                final int color, final int lightCoords, final boolean addBackFace, final Operation<Void> original,
                                @Local(argsOnly = true) final BlockAndTintGetter level, @Local(argsOnly = true) final BlockPos position,
                                @Local(argsOnly = true) final FluidState fluid, @Local final CardinalLighting lighting) {
        if (!BedrockTerrainLight.active() || !fluid.is(FluidTags.WATER)) {
            original.call(renderer, builder, x0, y0, z0, u0, v0, x1, y1, z1, u1, v1, x2, y2, z2, u2, v2, x3, y3, z3, u3, v3, color, lightCoords, addBackFace);
            return;
        }
        final Direction face = x0 == x1
            ? x0 - (position.getX() & 15) < 0.5F ? Direction.WEST : Direction.EAST
            : z0 - (position.getZ() & 15) < 0.5F ? Direction.NORTH : Direction.SOUTH;
        final float javaShade = lighting.up() * (face.getAxis() == Direction.Axis.Z ? lighting.north() : lighting.west());
        final int tint = ARGB.scaleRGB(color, BedrockWaterSurface.SIDE_SHADE / javaShade);
        final int light = LightCoordsUtil.getLightCoords(level, position.relative(face));
        bedrock$sideOrBottom(builder, position, new float[][]{{x0, y0, z0, u0, v0}, {x1, y1, z1, u1, v1}, {x2, y2, z2, u2, v2}, {x3, y3, z3, u3, v3}},
            tint, false, BedrockWaterSurface.SIDE_TRANSPARENCY, light, addBackFace);
    }

    /** Native side and bottom faces take one light from the cell they face and the blended biome transparency. */
    private static void bedrock$sideOrBottom(final VertexConsumer builder, final BlockPos position, final float[][] vertices,
                                             final int tint, final boolean still, final float transparencyShare,
                                             final int light, final boolean addBackFace) {
        final int[] colors = new int[4];
        for (int i = 0; i < 4; i++) {
            final int cornerX = Math.round(vertices[i][0]) - (position.getX() & 15);
            final int cornerZ = Math.round(vertices[i][2]) - (position.getZ() & 15);
            colors[i] = BedrockWaterSurface.color(tint, still, bedrock$transparency(position, cornerX, cornerZ, transparencyShare));
        }
        bedrock$face(builder, vertices, colors, new int[]{light, light, light, light}, addBackFace);
    }

    private static float bedrock$transparency(final BlockPos position, final int cornerX, final int cornerZ, final float share) {
        final ClientLevel biomes = Minecraft.getInstance().level;
        return share * BedrockWaterSurface.vertexTransparency(biomes, position.getX() + cornerX, position.getY(), position.getZ() + cornerZ);
    }

    private static void bedrock$face(final VertexConsumer builder, final float[][] vertices, final int[] colors, final int[] light,
                                     final boolean addBackFace) {
        for (int i = 0; i < 4; i++) {
            bedrock$vertex(builder, vertices[i], colors[i], light[i]);
        }
        if (addBackFace) {
            for (final int i : new int[]{0, 3, 2, 1}) {
                bedrock$vertex(builder, vertices[i], colors[i], light[i]);
            }
        }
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

    private static void bedrock$vertex(final VertexConsumer builder, final float[] vertex, final int color, final int lightCoords) {
        builder.addVertex(vertex[0], vertex[1], vertex[2], color, vertex[3], vertex[4], OverlayTexture.NO_OVERLAY, lightCoords, 0.0F, 1.0F, 0.0F);
    }
}
