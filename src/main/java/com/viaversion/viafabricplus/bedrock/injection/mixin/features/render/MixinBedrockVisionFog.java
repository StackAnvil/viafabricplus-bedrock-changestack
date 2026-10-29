/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.injection.mixin.features.render;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalRef;
import com.viaversion.viafabricplus.bedrock.render.light.BedrockLightmapExtractor;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.fog.FogRenderer;
import net.minecraft.client.renderer.fog.environment.BlindnessFogEnvironment;
import net.minecraft.client.renderer.fog.environment.FogEnvironment;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.material.FogType;
import net.raphimc.viabedrock.protocol.data.enums.Dimension;
import org.joml.Vector4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(FogRenderer.class)
public abstract class MixinBedrockVisionFog {

    @WrapOperation(method = "computeFogColor", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/fog/environment/FogEnvironment;getModifiedDarkness(Lnet/minecraft/world/entity/LivingEntity;FF)F"))
    private float deferBlindnessDimming(final FogEnvironment environment, final LivingEntity entity, final float voidDarkness,
                                       final float partialTick, final Operation<Float> original,
                                       @Local(argsOnly = true) final Camera camera,
                                       @Share("blindnessVisibility") final LocalRef<Float> visibility) {
        final float darkness = original.call(environment, entity, voidDarkness, partialTick);
        if (environment instanceof BlindnessFogEnvironment && entity.hasEffect(MobEffects.NIGHT_VISION)
            && !entity.hasEffect(MobEffects.DARKNESS) && camera.getFluidInCamera() == FogType.NONE
            && BedrockLightmapExtractor.dimension(Minecraft.getInstance()) == Dimension.OVERWORLD) {
            // Normalizing already dimmed RGB cancels the fade as soon as a channel becomes nonzero.
            visibility.set(1F - darkness);
            return 0F;
        }
        return darkness;
    }

    @Inject(method = "computeFogColor", at = @At("TAIL"))
    private void dimAfterNightVision(final CallbackInfo ci, @Local(argsOnly = true) final Vector4f color,
                                    @Share("blindnessVisibility") final LocalRef<Float> visibility) {
        final Float remaining = visibility.get();
        if (remaining != null) {
            final float factor = remaining * remaining;
            color.mul(factor, factor, factor, 1F);
        }
    }

}
