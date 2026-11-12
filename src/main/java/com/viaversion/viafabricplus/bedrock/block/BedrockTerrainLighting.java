/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.block;

import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.level.CardinalLighting;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.state.BlockState;
import net.raphimc.viabedrock.api.model.CustomBlockCulling;
import net.raphimc.viabedrock.api.model.CustomBlockFaceLighting;
import net.raphimc.viabedrock.api.model.CustomBlockLighting;

/** Adapts client world and physical quad coordinates to the shared native corner calculation. */
public final class BedrockTerrainLighting {

    private BedrockTerrainLighting() {
    }

    public static void prepare(final BlockAndTintGetter level, final BlockState state, final BlockPos pos,
                               final CustomBlockLighting material, final Direction faceDirection, final Direction shadeDirection,
                               final Positions positions, final Corners output) {
        final var direction = CustomBlockCulling.Direction.values()[faceDirection.ordinal()];
        final int innerAxis = direction.axis() == 0 ? 2 : 0;
        final int outerAxis = direction.axis() == 1 ? 2 : 1;
        float minInner = Float.POSITIVE_INFINITY, maxInner = Float.NEGATIVE_INFINITY;
        float minOuter = Float.POSITIVE_INFINITY, maxOuter = Float.NEGATIVE_INFINITY;
        float bound = direction.positive() ? Float.NEGATIVE_INFINITY : Float.POSITIVE_INFINITY;
        for (int i = 0; i < 4; i++) {
            minInner = Math.min(minInner, positions.coordinate(i, innerAxis));
            maxInner = Math.max(maxInner, positions.coordinate(i, innerAxis));
            minOuter = Math.min(minOuter, positions.coordinate(i, outerAxis));
            maxOuter = Math.max(maxOuter, positions.coordinate(i, outerAxis));
            bound = direction.positive() ? Math.max(bound, positions.coordinate(i, direction.axis())) : Math.min(bound, positions.coordinate(i, direction.axis()));
        }
        final float[][] vertices = new float[4][3];
        for (int i = 0; i < 4; i++) {
            for (int axis = 0; axis < 3; axis++) {
                vertices[i][axis] = positions.coordinate(i, axis);
            }
        }
        final Direction authored = shadeDirection == null ? faceDirection : shadeDirection;
        final float[] normal = normal(vertices, authored);
        final CardinalLighting cardinal = level.cardinalLighting();
        final float directional = CustomBlockLighting.directional(normal[0], normal[1], normal[2],
                cardinal.byFace(Direction.WEST), cardinal.byFace(Direction.EAST), cardinal.byFace(Direction.DOWN),
                cardinal.byFace(Direction.UP), cardinal.byFace(Direction.NORTH), cardinal.byFace(Direction.SOUTH));
        final int sourceLight = nativeLight(level, state, pos);
        final BlockPos.MutableBlockPos samplePos = new BlockPos.MutableBlockPos();
        final CustomBlockFaceLighting.Neighborhood neighborhood = (x, y, z) -> {
            samplePos.setWithOffset(pos, x, y, z);
            final BlockState sample = x == 0 && y == 0 && z == 0 ? state : level.getBlockState(samplePos);
            return new CustomBlockFaceLighting.Sample(nativeLight(level, sample, samplePos), sample.getShadeBrightness(level, samplePos), sample.isSolidRender());
        };
        final boolean outerPlane = CustomBlockFaceLighting.outerPlane(direction, bound);
        if (!outerPlane && CustomBlockFaceLighting.perVertex(material, vertices)) {
            final var sampled = CustomBlockFaceLighting.sampleVertices(vertices, normal, neighborhood);
            for (int i = 0; i < 4; i++) {
                output.corner(i, sampled[i].light(), material.shade(sampled[i].ambient(), directional));
            }
            return;
        }
        final var face = CustomBlockFaceLighting.sample(direction, outerPlane, state.isSolidRender(), sourceLight, material, directional, neighborhood);
        final float middleInner = (minInner + maxInner) * 0.5F, middleOuter = (minOuter + maxOuter) * 0.5F;
        for (int i = 0; i < 4; i++) {
            final float inner = positions.coordinate(i, innerAxis), outer = positions.coordinate(i, outerAxis);
            output.corner(i, face.corner(inner > middleInner, outer > middleOuter).light(), Math.clamp(face.shade(inner, outer), 0F, 1F));
        }
    }

    /** The face's continuous unit normal, oriented to its authored direction; degenerate quads use that direction. */
    static float[] normal(final float[][] vertices, final Direction authored) {
        final float ax = vertices[1][0] - vertices[0][0], ay = vertices[1][1] - vertices[0][1], az = vertices[1][2] - vertices[0][2];
        final float[] axis = {authored.getStepX(), authored.getStepY(), authored.getStepZ()};
        for (int third = 2; third < 4; third++) {
            final float bx = vertices[third][0] - vertices[0][0], by = vertices[third][1] - vertices[0][1], bz = vertices[third][2] - vertices[0][2];
            float x = ay * bz - az * by, y = az * bx - ax * bz, z = ax * by - ay * bx;
            final float length = (float) Math.sqrt(x * x + y * y + z * z);
            if (length > 1E-6F) {
                final float sign = x * axis[0] + y * axis[1] + z * axis[2] < 0F ? -1F : 1F;
                return new float[]{x / length * sign, y / length * sign, z / length * sign};
            }
        }
        return axis;
    }

    private static int nativeLight(final BlockAndTintGetter level, final BlockState state, final BlockPos pos) {
        return CustomBlockFaceLighting.withBlockEmission(LightCoordsUtil.pack(level.getBrightness(LightLayer.BLOCK, pos),
                level.getBrightness(LightLayer.SKY, pos)), state.getLightEmission());
    }

    @FunctionalInterface
    public interface Positions {

        float coordinate(int vertex, int axis);

    }

    @FunctionalInterface
    public interface Corners {

        void corner(int vertex, int light, float shade);

    }

}
