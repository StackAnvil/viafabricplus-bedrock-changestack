/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.injection.mixin.features.render;

import com.mojang.renderpearl.api.buffers.GpuBuffer;
import com.mojang.renderpearl.api.buffers.GpuBufferSlice;
import com.viaversion.viafabricplus.bedrock.injection.access.IBedrockActorDynamicData;
import com.viaversion.viafabricplus.bedrock.render.BedrockActorGlint;
import com.viaversion.viafabricplus.bedrock.render.BedrockActorTint;
import com.viaversion.viafabricplus.bedrock.render.BedrockActorPattern;
import net.minecraft.client.renderer.DynamicGpuData;
import net.minecraft.client.renderer.DynamicGpuDataStorageMapped;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(DynamicGpuData.class)
public abstract class MixinBedrockActorDynamicData implements IBedrockActorDynamicData {
    @Unique
    private DynamicGpuDataStorageMapped<BedrockActorGlint> bedrock$glint;

    @Unique
    private DynamicGpuDataStorageMapped<BedrockActorTint> bedrock$tint;

    @Unique
    private DynamicGpuDataStorageMapped<BedrockActorPattern> bedrock$pattern;

    @Override
    public GpuBufferSlice bedrock$writePattern(final BedrockActorPattern pattern) {
        if (this.bedrock$pattern == null) {
            this.bedrock$pattern = new DynamicGpuDataStorageMapped<>("Bedrock actor pattern", BedrockActorPattern.UNIFORM_SIZE,
                    GpuBuffer.USAGE_UNIFORM, 2);
        }
        return this.bedrock$pattern.writeData(pattern);
    }

    @Override
    public GpuBufferSlice bedrock$writeTint(final BedrockActorTint tint) {
        if (this.bedrock$tint == null) {
            // A full actor sweep can tint dozens of draws in one frame; resizing invalidates prepared slices.
            this.bedrock$tint = new DynamicGpuDataStorageMapped<>("Bedrock actor tint", BedrockActorTint.UNIFORM_SIZE,
                    GpuBuffer.USAGE_UNIFORM, 64);
        }
        return this.bedrock$tint.writeData(tint);
    }

    @Override
    public GpuBufferSlice bedrock$writeGlint(final BedrockActorGlint glint) {
        if (this.bedrock$glint == null) {
            this.bedrock$glint = new DynamicGpuDataStorageMapped<>("Bedrock actor glint", BedrockActorGlint.UNIFORM_SIZE,
                    GpuBuffer.USAGE_UNIFORM, 2);
        }
        return this.bedrock$glint.writeData(glint);
    }

    @Inject(method = "reset", at = @At("RETURN"))
    private void bedrock$endFrame(final CallbackInfo ci) {
        if (this.bedrock$glint != null) this.bedrock$glint.endFrame();
        if (this.bedrock$tint != null) this.bedrock$tint.endFrame();
        if (this.bedrock$pattern != null) this.bedrock$pattern.endFrame();
    }

    @Inject(method = "close", at = @At("RETURN"))
    private void bedrock$close(final CallbackInfo ci) {
        if (this.bedrock$pattern != null) {
            this.bedrock$pattern.close();
            this.bedrock$pattern = null;
        }
        if (this.bedrock$tint != null) {
            this.bedrock$tint.close();
            this.bedrock$tint = null;
        }
        if (this.bedrock$glint != null) {
            this.bedrock$glint.close();
            this.bedrock$glint = null;
        }
    }
}
