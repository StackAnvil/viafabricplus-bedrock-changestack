/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.injection.mixin.compat.sodium;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.viaversion.viafabricplus.bedrock.block.BedrockSodiumLightData;
import com.viaversion.viafabricplus.bedrock.render.light.BedrockSodiumFluidQuad;
import com.viaversion.viafabricplus.bedrock.render.light.BedrockTerrainLight;
import com.viaversion.viafabricplus.bedrock.render.light.BedrockWaterSurface;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.LocalCapture;

/** Sodium's fluid quads with the same native water faces as {@code MixinBedrockWaterSurface}. */
@Pseudo
@Mixin(targets = "net.caffeinemc.mods.sodium.client.render.chunk.compile.pipeline.DefaultFluidRenderer", remap = false)
public abstract class MixinSodiumWaterSurface {
    @Shadow @Final private int[] quadColors;
    @Shadow @Final private float[] brightness;
    /** Whether the top face that updateQuad prepared last may draw its underside. */
    @Unique private boolean bedrock$topUnderside = true;

    // Sodium converts the colors to ABGR before this point; the change scales all three color channels alike and
    // replaces only the alpha byte, which is the top byte in both layouts.
    @Inject(method = "updateQuad", at = @At("TAIL"), locals = LocalCapture.CAPTURE_FAILHARD)
    private void nativeWaterSurface(@Coerce final Object quad, @Coerce final BlockAndTintGetter level, final BlockPos position,
                                    @Coerce final Object lighter, final Direction direction, @Coerce final Object facing,
                                    final float faceBrightness, @Coerce final Object colorProvider, final FluidState fluid,
                                    final CallbackInfo ci, final int normal, @Coerce final Object lightData) {
        final boolean nativeWater = BedrockTerrainLight.active() && fluid.is(FluidTags.WATER);
        if (direction == Direction.UP) {
            this.bedrock$topUnderside = !nativeWater || BedrockWaterSurface.drawsTopUnderside(level.getBlockState(position.above()));
        }
        if (!nativeWater) return;
        final boolean still;
        if (direction == Direction.UP) {
            final Vec3 flow = fluid.getFlow(level, position);
            still = flow.x == 0.0 && flow.z == 0.0;
        } else {
            still = direction == Direction.DOWN;
        }
        final BedrockSodiumFluidQuad vertices = (BedrockSodiumFluidQuad) quad;
        final int[] light = ((BedrockSodiumLightData) lightData).viaFabricPlusBedrock$light();
        final ClientLevel biomes = Minecraft.getInstance().level;
        final float share = direction.getAxis().isHorizontal() ? BedrockWaterSurface.SIDE_TRANSPARENCY : 1F;
        for (int i = 0; i < 4; i++) {
            final int cornerX = Math.round(vertices.getX(i));
            final int cornerZ = Math.round(vertices.getZ(i));
            final float transparency = share * BedrockWaterSurface.vertexTransparency(biomes, position.getX() + cornerX, position.getY(), position.getZ() + cornerZ);
            this.quadColors[i] = BedrockWaterSurface.color(this.quadColors[i], still, transparency);
        }
        if (direction != Direction.UP) {
            // Native side and bottom faces take the flat light of the cell they face and a fixed shade, without AO.
            final int faceLight = LightCoordsUtil.getLightCoords(level, position.relative(direction));
            final float shade = direction == Direction.DOWN ? BedrockWaterSurface.BOTTOM_SHADE : BedrockWaterSurface.SIDE_SHADE;
            for (int i = 0; i < 4; i++) {
                light[i] = faceLight;
                this.brightness[i] = shade;
            }
            return;
        }
        // Native top faces take the averaged light of the cells above and no corner shading.
        final BlockPos.MutableBlockPos cell = new BlockPos.MutableBlockPos();
        final int[] cells = new int[4];
        for (int i = 0; i < 4; i++) {
            final int cornerX = Math.round(vertices.getX(i));
            final int cornerZ = Math.round(vertices.getZ(i));
            for (int j = 0; j < 4; j++) {
                cell.set(position.getX() + cornerX - 1 + (j & 1), position.getY() + 1, position.getZ() + cornerZ - 1 + (j >> 1));
                cells[j] = LightCoordsUtil.getLightCoords(level, cell);
            }
            light[i] = BedrockWaterSurface.topVertexLight(cells[0], cells[1], cells[2], cells[3]);
            this.brightness[i] = faceBrightness;
        }
    }

    // Sodium draws a source block's underside only when a flood fill through its neighbours reaches open space from both
    // sides (exposure 3). Native draws it whenever the block above does not hide it, for example under glass.
    @WrapOperation(method = "render", at = @At(value = "INVOKE", target = "Lnet/caffeinemc/mods/sodium/client/render/chunk/compile/pipeline/DefaultFluidRenderer;getUpFaceExposureByNeighbors(Lnet/minecraft/client/renderer/block/BlockAndTintGetter;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/material/FluidState;)I"))
    private int nativeTopExposure(@Coerce final Object renderer, final BlockAndTintGetter level, final BlockPos position,
                                  final FluidState fluid, final Operation<Integer> original) {
        if (BedrockTerrainLight.active() && fluid.is(FluidTags.WATER)
            && BedrockWaterSurface.drawsTopUnderside(level.getBlockState(position.above()))) {
            return 3;
        }
        return original.call(renderer, level, position, fluid);
    }

    // The second quad of render's top face is its flipped underside; updateQuad runs once before both.
    @WrapOperation(method = "render", at = @At(value = "INVOKE", ordinal = 1, target = "Lnet/caffeinemc/mods/sodium/client/render/chunk/compile/pipeline/DefaultFluidRenderer;writeQuad(Lnet/caffeinemc/mods/sodium/client/render/chunk/compile/buffers/ChunkModelBuilder;Lnet/caffeinemc/mods/sodium/client/render/chunk/translucent_sorting/TranslucentGeometryCollector;Lnet/caffeinemc/mods/sodium/client/render/chunk/terrain/material/Material;Lnet/minecraft/core/BlockPos;Lnet/caffeinemc/mods/sodium/client/model/quad/ModelQuadView;Lnet/caffeinemc/mods/sodium/client/model/quad/properties/ModelQuadFacing;Z)V"))
    private void nativeTopUnderside(@Coerce final Object renderer, @Coerce final Object builder, @Coerce final Object collector,
                                    @Coerce final Object material, final BlockPos offset, @Coerce final Object quad,
                                    @Coerce final Object facing, final boolean flip, final Operation<Void> original) {
        if (this.bedrock$topUnderside) {
            original.call(renderer, builder, collector, material, offset, quad, facing, flip);
        }
    }
}
