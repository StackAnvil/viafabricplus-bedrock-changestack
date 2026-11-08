/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.injection.mixin.features.input;

import com.viaversion.viafabricplus.bedrock.input.BedrockItemUse;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(KeyMapping.class)
public abstract class MixinUseKeyMapping {
    @Inject(method = "setDown", at = @At("TAIL"))
    private void retainUseRelease(final boolean down, final CallbackInfo ci) {
        final var client = Minecraft.getInstance();
        if (!down && client != null && client.options != null && (Object) this == client.options.keyUse) {
            BedrockItemUse.releaseKey();
        }
    }
}
