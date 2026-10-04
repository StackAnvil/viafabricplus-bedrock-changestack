/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.injection.mixin.features.sound;

import com.mojang.blaze3d.audio.Channel;
import com.viaversion.viafabricplus.bedrock.appearance.BedrockPcmStream;
import net.minecraft.client.sounds.AudioStream;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Channel.class)
public abstract class MixinBedrockPcmChannel {
    @Shadow private AudioStream stream;

    @Inject(method = "removeProcessedBuffers", at = @At("RETURN"))
    private void removedPcmBuffers(final CallbackInfoReturnable<Integer> result) {
        if (this.stream instanceof BedrockPcmStream pcm) pcm.processed(result.getReturnValue());
    }
}
