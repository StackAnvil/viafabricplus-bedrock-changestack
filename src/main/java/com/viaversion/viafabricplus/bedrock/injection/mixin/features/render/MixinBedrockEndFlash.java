/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.injection.mixin.features.render;

import com.viaversion.viafabricplus.bedrock.render.light.BedrockEndFlash;
import com.viaversion.viafabricplus.bedrock.render.light.BedrockLightmapExtractor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.EndFlashState;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.raphimc.viabedrock.protocol.data.enums.Dimension;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(EndFlashState.class)
public abstract class MixinBedrockEndFlash {
    @Shadow
    private float intensity;
    @Shadow
    private float oldIntensity;
    @Shadow
    private float xAngle;
    @Shadow
    private float yAngle;

    @Unique
    private final RandomSource viaFabricPlusBedrock$random = RandomSource.create();
    @Unique
    private BedrockEndFlash viaFabricPlusBedrock$schedule;
    @Unique
    private boolean viaFabricPlusBedrock$native;

    @Inject(method = "tick", at = @At("HEAD"), cancellable = true)
    private void nativeSchedule(final long clockTime, final CallbackInfo ci) {
        final Minecraft minecraft = Minecraft.getInstance();
        this.viaFabricPlusBedrock$native = BedrockLightmapExtractor.dimension(minecraft) == Dimension.END;
        if (!this.viaFabricPlusBedrock$native) {
            this.viaFabricPlusBedrock$schedule = null;
            return;
        }
        if (this.viaFabricPlusBedrock$schedule == null) {
            this.viaFabricPlusBedrock$schedule = new BedrockEndFlash(this.viaFabricPlusBedrock$random::nextFloat);
            this.viaFabricPlusBedrock$newAngles();
        }
        if (this.viaFabricPlusBedrock$schedule.tick()) this.viaFabricPlusBedrock$newAngles();
        this.oldIntensity = this.intensity;
        this.intensity = this.viaFabricPlusBedrock$schedule.intensity(viaFabricPlusBedrock$dragon(minecraft));
        ci.cancel();
    }

    @Inject(method = "getIntensity", at = @At("HEAD"), cancellable = true)
    private void currentIntensity(final float partialTicks, final CallbackInfoReturnable<Float> cir) {
        if (this.viaFabricPlusBedrock$native) cir.setReturnValue(this.intensity);
    }

    @Unique
    private void viaFabricPlusBedrock$newAngles() {
        // Native flash orientation is not mapped to Java's flash quad yet; keep Java's angle ranges.
        this.xAngle = Mth.randomBetween(this.viaFabricPlusBedrock$random, -60F, 10F);
        this.yAngle = Mth.randomBetween(this.viaFabricPlusBedrock$random, -180F, 180F);
    }

    @Unique
    private static boolean viaFabricPlusBedrock$dragon(final Minecraft minecraft) {
        if (minecraft.level == null) return false;
        for (final Entity entity : minecraft.level.entitiesForRendering()) {
            if (entity instanceof EnderDragon && !entity.isRemoved()) return true;
        }
        return false;
    }
}
