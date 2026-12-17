/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.injection.mixin.features.particle;

import com.viaversion.viafabricplus.ViaFabricPlus;
import com.viaversion.viafabricplus.bedrock.appearance.BedrockParticlePlayback;
import com.viaversion.viafabricplus.bedrock.appearance.BedrockImpactParticles;
import com.viaversion.viafabricplus.bedrock.render.light.BedrockRenderingMetadata;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleEngine;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.state.level.ParticlesRenderState;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.world.item.Items;
import net.raphimc.viabedrock.api.BedrockProtocolVersion;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ParticleEngine.class)
public abstract class MixinBedrockParticleEngine {
    @Inject(method = "createParticle", at = @At("RETURN"))
    private void placeImpactFragments(final ParticleOptions options, final double x, final double y, final double z,
                                      final double dx, final double dy, final double dz, final CallbackInfoReturnable<Particle> ci) {
        if (!(options instanceof ItemParticleOption item) || !(item.getItem().is(Items.ICE_BALL) || item.getItem().is(Items.SNOWBALL))) return;
        final Particle particle = ci.getReturnValue();
        final var level = Minecraft.getInstance().level;
        if (particle == null || level == null || !(BedrockRenderingMetadata.active()
                || BedrockProtocolVersion.BEDROCK_LATEST.equals(ViaFabricPlus.api().targetVersion()))) return;

        final var box = particle.getBoundingBox();
        final var shift = BedrockImpactParticles.clearance(box, level.getBlockCollisions(null, box));
        if (shift != null && level.noCollision(box.move(shift))) {
            particle.setPos(x + shift.x, y + shift.y, z + shift.z);
        }
    }

    @Inject(method = "extract", at = @At("TAIL"))
    private void extractBedrockParticles(final ParticlesRenderState state, final Frustum frustum,
                                        final Camera camera, final float partialTick, final CallbackInfo ci) {
        BedrockParticlePlayback.extract(state, frustum, camera);
    }

    @Inject(method = "clearParticles", at = @At("HEAD"))
    private void clearBedrockParticles(final CallbackInfo ci) {
        BedrockParticlePlayback.stop();
    }
}
