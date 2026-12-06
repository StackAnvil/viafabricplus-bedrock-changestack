/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.injection.mixin.compat.sodium;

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

    // Sodium converts the colors to ABGR before this point; the change scales all three color channels alike and
    // replaces only the alpha byte, which is the top byte in both layouts.
    @Inject(method = "updateQuad", at = @At("TAIL"), locals = LocalCapture.CAPTURE_FAILHARD)
    private void nativeWaterSurface(@Coerce final Object quad, @Coerce final BlockAndTintGetter level, final BlockPos position,
                                    @Coerce final Object lighter, final Direction direction, @Coerce final Object facing,
                                    final float faceBrightness, @Coerce final Object colorProvider, final FluidState fluid,
                                    final CallbackInfo ci, final int normal, @Coerce final Object lightData) {
        if (!BedrockTerrainLight.active() || !fluid.is(FluidTags.WATER)) return;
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
}
