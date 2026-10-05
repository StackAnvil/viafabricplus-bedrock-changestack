/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.injection.mixin.features.render;

import com.viaversion.viafabricplus.bedrock.camera.BedrockCameraShake;

import net.minecraft.client.Camera;
import net.minecraft.world.phys.Vec3;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Camera.class)
public abstract class MixinBedrockCameraShake {
    @Shadow private float xRot;
    @Shadow private float yRot;
    @Shadow private Vec3 position;

    @Shadow
    protected abstract void setRotation(float yaw, float pitch);

    @Shadow
    protected abstract void setPosition(Vec3 position);

    @Inject(method = "alignWithEntity", at = @At("TAIL"))
    private void applyServerShake(final float partialTick, final CallbackInfo ci) {
        final var timeline = BedrockCameraShake.advance();
        if (!BedrockCameraShake.enabled()) return;
        final var state = timeline.snapshot();
        if (state.rotational() > 0) {
            final var rotation = timeline.offset(1);
            final float degrees = 180F / (float) Math.PI;
            this.setRotation(
                    this.yRot + rotation.y() * degrees, this.xRot + rotation.x() * degrees);
        }
        if (state.positional() > 0) {
            final var position = timeline.offset(0);
            this.setPosition(this.position.add(position.x(), position.y(), position.z()));
        }
    }
}
