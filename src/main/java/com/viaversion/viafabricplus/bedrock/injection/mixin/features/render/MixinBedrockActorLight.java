/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.injection.mixin.features.render;

import com.viaversion.viafabricplus.bedrock.render.light.BedrockActorLight;
import com.viaversion.viafabricplus.bedrock.render.light.BedrockLightmapExtractor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Lights actors from the native top and feet cells instead of Java's eye cell. */
@Mixin(EntityRenderer.class)
public abstract class MixinBedrockActorLight<T extends Entity> {
    @Shadow protected abstract int getBlockLightLevel(T entity, BlockPos pos);

    @Shadow protected abstract int getSkyLightLevel(T entity, BlockPos pos);

    @Inject(method = "getPackedLightCoords", at = @At("HEAD"), cancellable = true)
    private void sampleNativeCells(final T entity, final float partialTicks, final CallbackInfoReturnable<Integer> cir) {
        if (BedrockLightmapExtractor.lightingDimension(Minecraft.getInstance()) == null) return;
        // Renderer overrides such as burning entities keep their Java block and sky levels at each native cell.
        cir.setReturnValue(BedrockActorLight.packedLight(entity.getX(), entity.getZ(), entity.getBoundingBox(),
                pos -> this.getBlockLightLevel(entity, pos), pos -> this.getSkyLightLevel(entity, pos)));
    }
}
