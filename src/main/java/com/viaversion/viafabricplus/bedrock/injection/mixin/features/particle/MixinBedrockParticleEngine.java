/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.injection.mixin.features.particle;

import com.viaversion.viafabricplus.bedrock.appearance.BedrockParticlePlayback;
import net.minecraft.client.Camera;
import net.minecraft.client.particle.ParticleEngine;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.state.level.ParticlesRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ParticleEngine.class)
public abstract class MixinBedrockParticleEngine {
    @Inject(method = "extract", at = @At("TAIL"))
    private void extractBedrockParticles(final ParticlesRenderState state, final Frustum frustum,
                                        final Camera camera, final float partialTick, final CallbackInfo ci) {
        BedrockParticlePlayback.extract(state, frustum, camera, partialTick);
    }

    @Inject(method = "clearParticles", at = @At("HEAD"))
    private void clearBedrockParticles(final CallbackInfo ci) {
        BedrockParticlePlayback.stop();
    }
}
