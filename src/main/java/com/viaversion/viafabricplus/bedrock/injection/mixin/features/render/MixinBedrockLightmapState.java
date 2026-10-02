/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.injection.mixin.features.render;

import com.viaversion.viafabricplus.bedrock.injection.access.IBedrockLightmapState;
import com.viaversion.viafabricplus.bedrock.render.light.BedrockLightmapParameters;
import net.minecraft.client.renderer.state.LightmapRenderState;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(LightmapRenderState.class)
public abstract class MixinBedrockLightmapState implements IBedrockLightmapState {
    @Unique private @Nullable BedrockLightmapParameters viaFabricPlusBedrock$parameters;

    @Override
    public @Nullable BedrockLightmapParameters viaFabricPlusBedrock$lightmap() {
        return this.viaFabricPlusBedrock$parameters;
    }

    @Override
    public void viaFabricPlusBedrock$lightmap(final @Nullable BedrockLightmapParameters parameters) {
        this.viaFabricPlusBedrock$parameters = parameters;
    }
}
