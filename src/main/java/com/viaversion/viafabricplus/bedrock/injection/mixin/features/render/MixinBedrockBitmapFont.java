/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2021-2026 the original authors
 *                         - Florian Reuth <git@florianreuth.de>
 *                         - RK_01/RaphiMC
 * Copyright (C) 2023-2026 ViaVersion and contributors
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>.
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
