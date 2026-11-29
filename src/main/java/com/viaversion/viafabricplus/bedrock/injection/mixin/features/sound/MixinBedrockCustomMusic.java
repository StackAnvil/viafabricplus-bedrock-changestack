/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.injection.mixin.features.sound;

import com.viaversion.viafabricplus.bedrock.appearance.BedrockCustomMusic;
import net.minecraft.client.sounds.MusicManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Bedrock plays custom and ambient music on one channel, so ambient music waits while custom music is queued. */
@Mixin(MusicManager.class)
public abstract class MixinBedrockCustomMusic {
    @Inject(method = "tick", at = @At("HEAD"), cancellable = true)
    private void waitForCustomMusic(final CallbackInfo ci) {
        if (BedrockCustomMusic.active()) ci.cancel();
    }
}
