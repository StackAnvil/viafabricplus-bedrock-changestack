/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.injection.mixin.features.render;

import com.viaversion.viafabricplus.bedrock.injection.access.IBedrockDynamicTexture;
import net.minecraft.client.renderer.texture.DynamicTexture;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(DynamicTexture.class)
public abstract class MixinBedrockDynamicTexture implements IBedrockDynamicTexture {
    @Unique private long bedrock$uploadGeneration;

    @Inject(method = "upload", at = @At("RETURN"))
    private void rememberUpload(final CallbackInfo ci) {
        this.bedrock$uploadGeneration++;
    }

    @Override
    public long bedrock$uploadGeneration() {
        return this.bedrock$uploadGeneration;
    }
}
