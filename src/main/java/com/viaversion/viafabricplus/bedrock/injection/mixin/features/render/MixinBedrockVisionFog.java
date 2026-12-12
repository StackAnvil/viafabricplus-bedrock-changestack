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
import com.viaversion.viafabricplus.bedrock.render.light.BedrockLightmapMath;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.fog.FogRenderer;
import net.minecraft.client.renderer.fog.environment.BlindnessFogEnvironment;
import net.minecraft.client.renderer.fog.environment.FogEnvironment;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.material.FogType;
import net.raphimc.viabedrock.protocol.data.enums.Dimension;
import org.spongepowered.asm.mixin.Mixin;
import org.joml.Vector4f;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(FogRenderer.class)
public abstract class MixinBedrockVisionFog {

    @WrapOperation(method = "computeFogColor", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/fog/environment/FogEnvironment;getModifiedDarkness(Lnet/minecraft/world/entity/LivingEntity;FF)F"))
    private float captureBlindnessVisibility(final FogEnvironment environment, final LivingEntity entity, final float voidDarkness,
                                            final float partialTick, final Operation<Float> original,
                                            @Local(argsOnly = true) final Camera camera,
                                            @Share("blindnessVisibility") final LocalRef<Float> visibility) {
        final float darkness = original.call(environment, entity, voidDarkness, partialTick);
        if (environment instanceof BlindnessFogEnvironment && entity.hasEffect(MobEffects.NIGHT_VISION)
            && !entity.hasEffect(MobEffects.DARKNESS) && camera.getFluidInCamera() == FogType.NONE
            && BedrockLightmapExtractor.lightingDimension(Minecraft.getInstance()) == Dimension.OVERWORLD) {
            // Native fades night-vision strength as well as the fog RGB, using the same tick-based visibility.
            final float remaining = 1F - darkness;
            visibility.set(remaining * remaining);
        }
        return darkness;
    }

    @WrapOperation(method = "computeFogColor", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/GameRenderer;nightVisionScale(Lnet/minecraft/world/entity/LivingEntity;F)F"))
    private float fadeNightVision(final LivingEntity entity, final float partialTick, final Operation<Float> original,
                                 @Share("blindnessVisibility") final LocalRef<Float> visibility) {
        final float strength = original.call(entity, partialTick);
        return visibility.get() != null ? strength * visibility.get() : strength;
    }

    @WrapOperation(method = "computeFogColor", at = @At(value = "INVOKE", target = "Ljava/lang/Math;max(FF)F", ordinal = 1))
    private float boundBlindnessNormalization(final float red, final float greenBlue, final Operation<Float> original,
                                             @Share("blindnessVisibility") final LocalRef<Float> visibility) {
        final float maximum = original.call(red, greenBlue);
        // Current native controls cap reciprocal brightness at 255, including the first two daytime expiry steps.
        return visibility.get() != null ? Math.max(maximum, 1F / 255F) : maximum;
    }

    @Inject(method = "computeFogColor", at = @At("TAIL"))
    private void brightenLavaFog(final Camera camera, final float partialTicks, final ClientLevel level, final int renderDistance,
                                 final float darkenWorldAmount, final Vector4f dest, final CallbackInfo ci) {
        if (camera.getFluidInCamera() != FogType.LAVA || BedrockLightmapExtractor.lightingDimension(Minecraft.getInstance()) == null
            || !(camera.entity() instanceof LivingEntity living) || !living.hasEffect(MobEffects.NIGHT_VISION)) return;
        // Java already brightened a color without a zero channel when darkness is absent.
        if (!living.hasEffect(MobEffects.DARKNESS) && dest.x != 0F && dest.y != 0F && dest.z != 0F) return;
        BedrockLightmapMath.lavaNightVision(dest, GameRenderer.nightVisionScale(living, partialTicks));
    }

}
