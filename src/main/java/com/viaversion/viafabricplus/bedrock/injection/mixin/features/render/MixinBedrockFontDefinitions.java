/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.injection.mixin.features.render;

import com.viaversion.viafabricplus.bedrock.ViaFabricPlusBedrock;
import com.viaversion.viafabricplus.bedrock.render.font.BedrockFontDefinitions;
import java.util.List;
import net.minecraft.client.gui.font.FontManager;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.Resource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(FontManager.class)
public abstract class MixinBedrockFontDefinitions {
    @ModifyVariable(method = "loadResourceStack", at = @At("HEAD"), argsOnly = true)
    private static List<Resource> selectBedrockFonts(final List<Resource> stack, final List<Resource> original, final Identifier font) {
        return BedrockFontDefinitions.visible(stack, font, ViaFabricPlusBedrock.impl().settings().bedrockFonts().isActive());
    }
}
