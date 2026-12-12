/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.injection.mixin.features.render;

import com.mojang.blaze3d.font.GlyphProvider;
import com.viaversion.viafabricplus.bedrock.render.font.BedrockBitmapFont;
import java.util.List;
import net.minecraft.client.gui.font.FontManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * Java's font preparation asks every provider for every codepoint before the font sets exist. Search the joined pages
 * there as well. The caller's list keeps the fallback that is inserted first and the separate pages it owns.
 */
@Mixin(FontManager.class)
public abstract class MixinBedrockFontWarmup {
    @ModifyVariable(method = "finalizeProviderLoading", argsOnly = true,
            at = @At(value = "INVOKE", target = "Ljava/util/List;add(ILjava/lang/Object;)V", shift = At.Shift.AFTER))
    private List<GlyphProvider.Conditional> searchJoinedPages(final List<GlyphProvider.Conditional> providers) {
        return BedrockBitmapFont.joinPages(providers);
    }
}
