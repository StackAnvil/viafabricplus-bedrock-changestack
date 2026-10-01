/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.injection.mixin.features.sound;

import com.viaversion.viafabricplus.bedrock.appearance.BedrockSoundPlayback;
import com.viaversion.viafabricplus.bedrock.injection.access.IBedrockSoundEngine;
import net.minecraft.client.sounds.ChannelAccess;
import net.minecraft.client.sounds.SoundEngine;
import net.minecraft.sounds.SoundSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(SoundEngine.class)
public abstract class MixinBedrockSoundEngine implements IBedrockSoundEngine {
    @Accessor("loaded") public abstract boolean viaFabricPlusBedrock$isLoaded();
    @Accessor("channelAccess") public abstract ChannelAccess viaFabricPlusBedrock$channels();
    @Invoker("calculateVolume") public abstract float viaFabricPlusBedrock$categoryGain(float volume, SoundSource source);

    @Inject(method = "stopAll", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/sounds/ChannelAccess;clear()V", shift = At.Shift.AFTER))
    private void clearBedrockBuffers(final CallbackInfo ci) {
        BedrockSoundPlayback.cleared((SoundEngine) (Object) this);
    }

    @Inject(method = "emergencyShutdown", at = @At("TAIL"))
    private void abandonBedrockBuffers(final CallbackInfo ci) {
        BedrockSoundPlayback.abandoned((SoundEngine) (Object) this);
    }

    @Inject(method = "tick", at = @At("TAIL"))
    private void tickBedrockSounds(final boolean paused, final CallbackInfo ci) {
        BedrockSoundPlayback.tick((SoundEngine) (Object) this);
    }

    @Inject(method = "pauseAllExcept", at = @At("TAIL"))
    private void pauseBedrockSounds(final SoundSource[] except, final CallbackInfo ci) {
        BedrockSoundPlayback.pause((SoundEngine) (Object) this, except);
    }

    @Inject(method = "resume", at = @At("TAIL"))
    private void resumeBedrockSounds(final CallbackInfo ci) {
        BedrockSoundPlayback.resume((SoundEngine) (Object) this);
    }
}
