/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.injection.mixin.features.render;

import com.mojang.blaze3d.font.GlyphProvider;
import com.viaversion.viafabricplus.bedrock.render.font.BedrockBitmapFont;
import java.io.IOException;
import net.minecraft.client.gui.font.providers.BitmapProvider;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(BitmapProvider.Definition.class)
public abstract class MixinBedrockBitmapFont {
    @Shadow @Final private Identifier file;
    @Shadow @Final private int[][] codepointGrid;
    @Shadow @Final private int height;
    @Shadow @Final private int ascent;

    @Inject(method = "load", at = @At("HEAD"), cancellable = true)
    private void retainNativeMetrics(final ResourceManager resources, final CallbackInfoReturnable<GlyphProvider> cir) throws IOException {
        if (BedrockBitmapFont.ownsUnicode(this.file)) {
            cir.setReturnValue(BedrockBitmapFont.loadUnicode(resources, this.file, this.codepointGrid, this.height, this.ascent));
        } else if (BedrockBitmapFont.ownsSmooth(this.file)) {
            cir.setReturnValue(BedrockBitmapFont.loadSmooth(resources, this.file, this.codepointGrid));
        }
    }
    @Inject(method = "load", at = @At("RETURN"), cancellable = true)
    private void retainNativeBitmapPage(final ResourceManager resources, final CallbackInfoReturnable<GlyphProvider> cir) throws IOException {
        if (BedrockBitmapFont.ownsBitmap(this.file)) {
            cir.setReturnValue(BedrockBitmapFont.loadBitmap(cir.getReturnValue(), resources, this.file, this.codepointGrid));
        }
    }
}
