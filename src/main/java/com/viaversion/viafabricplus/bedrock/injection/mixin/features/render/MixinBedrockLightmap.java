/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.injection.mixin.features.render;

import com.mojang.renderpearl.api.textures.GpuTextureView;
import com.viaversion.viafabricplus.bedrock.injection.access.IBedrockLightmapState;
import com.viaversion.viafabricplus.bedrock.render.light.BedrockLightmapRenderer;
import net.minecraft.client.renderer.Lightmap;
import net.minecraft.client.renderer.state.LightmapRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Lightmap.class)
public abstract class MixinBedrockLightmap {
    @Shadow public abstract GpuTextureView getTextureView();
    @Unique private BedrockLightmapRenderer viaFabricPlusBedrock$renderer;

    @Inject(method = "render", at = @At("HEAD"), cancellable = true)
    private void renderNative(final LightmapRenderState state, final CallbackInfo ci) {
        final var parameters = ((IBedrockLightmapState) state).viaFabricPlusBedrock$lightmap();
        if (parameters == null) return;
        if (state.needsUpdate) {
            if (this.viaFabricPlusBedrock$renderer == null) this.viaFabricPlusBedrock$renderer = new BedrockLightmapRenderer();
            this.viaFabricPlusBedrock$renderer.render(this.getTextureView(), parameters);
        }
        ci.cancel();
    }

    @Inject(method = "close", at = @At("TAIL"))
    private void closeNative(final CallbackInfo ci) {
        if (this.viaFabricPlusBedrock$renderer != null) {
            this.viaFabricPlusBedrock$renderer.close();
            this.viaFabricPlusBedrock$renderer = null;
        }
    }
}
