/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.injection.mixin.features.render;

import com.mojang.blaze3d.font.GlyphBitmap;
import com.mojang.blaze3d.font.GlyphInfo;
import com.viaversion.viafabricplus.bedrock.render.font.BedrockTrueTypeFont;
import net.minecraft.client.gui.font.FontTexture;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

@Mixin(FontTexture.class)
public abstract class MixinBedrockTrueTypeAtlas {
    // Native glyph quads use exact cache boundaries before nearest sampling.
    @ModifyConstant(method = "add", constant = @Constant(floatValue = 0.01F))
    private float retainNativeTextureBounds(final float inset, final GlyphInfo info, final GlyphBitmap bitmap) {
        return BedrockTrueTypeFont.usesNativeSampling(bitmap) ? 0 : inset;
    }
}
