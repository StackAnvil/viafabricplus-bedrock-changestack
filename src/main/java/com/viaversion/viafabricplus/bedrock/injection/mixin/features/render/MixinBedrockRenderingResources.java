/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.injection.mixin.features.render;

import com.viaversion.viafabricplus.bedrock.render.light.BedrockRenderingMetadata;
import com.viaversion.viafabricplus.bedrock.render.hud.BedrockScoreboardImages;
import com.viaversion.viafabricplus.bedrock.screen.ui.BedrockUiContext;
import com.viaversion.viafabricplus.bedrock.screen.ui.NativeHudResources;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.resources.ReloadableResourceManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ReloadableResourceManager.class)
public abstract class MixinBedrockRenderingResources {
    @Inject(method = "<init>", at = @At("RETURN"))
    private void registerNativeMetadata(final PackType type, final CallbackInfo ci) {
        if (type == PackType.CLIENT_RESOURCES) {
            ((ReloadableResourceManager) (Object) this).registerReloadListener(new BedrockRenderingMetadata());
            ((ReloadableResourceManager) (Object) this).registerReloadListener(new BedrockScoreboardImages());
            ((ReloadableResourceManager) (Object) this).registerReloadListener(new NativeHudResources());
            ((ReloadableResourceManager) (Object) this).registerReloadListener(new BedrockUiContext());
        }
    }
}
