/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.injection.mixin.features.render;

import com.mojang.blaze3d.font.GlyphProvider;
import com.viaversion.viafabricplus.bedrock.render.font.BedrockTrueTypeFont;
import java.io.IOException;
import net.minecraft.client.gui.font.providers.TrueTypeGlyphProviderDefinition;
import net.minecraft.server.packs.resources.ResourceManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(TrueTypeGlyphProviderDefinition.class)
public abstract class MixinBedrockTrueTypeFont {
    @Inject(method = "load", at = @At("HEAD"), cancellable = true)
    private void retainNativeRaster(final ResourceManager resources, final CallbackInfoReturnable<GlyphProvider> result) throws IOException {
        final var definition = (TrueTypeGlyphProviderDefinition) (Object) this;
        if (BedrockTrueTypeFont.owns(definition.location())) {
            final var font = BedrockTrueTypeFont.load(resources, definition.location(), definition.skip());
            if (font != null) result.setReturnValue(font);
        }
    }
}
