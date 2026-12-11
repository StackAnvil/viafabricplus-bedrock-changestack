/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.injection.mixin.features.render;

import com.mojang.blaze3d.font.GlyphProvider;
import com.viaversion.viafabricplus.bedrock.render.font.BedrockBitmapFont;
import java.util.List;
import net.minecraft.client.gui.font.FontSet;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(FontSet.class)
public abstract class MixinBedrockFontPages {
    @ModifyVariable(method = "reload(Ljava/util/List;Ljava/util/Set;)V", at = @At("HEAD"), argsOnly = true)
    private List<GlyphProvider.Conditional> joinNativePages(final List<GlyphProvider.Conditional> providers) {
        return BedrockBitmapFont.joinPages(providers);
    }
}
