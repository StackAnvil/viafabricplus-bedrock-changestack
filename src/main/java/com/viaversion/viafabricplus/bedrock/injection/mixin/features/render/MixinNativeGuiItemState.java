/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.injection.mixin.features.render;

import com.viaversion.viafabricplus.bedrock.injection.access.IBedrockGuiItemOpacity;
import net.minecraft.client.renderer.state.gui.GuiItemRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(GuiItemRenderState.class)
public abstract class MixinNativeGuiItemState implements IBedrockGuiItemOpacity {
    @Unique private float nativeItemOpacity = 1;

    @Override public float stackanvil$itemOpacity() { return this.nativeItemOpacity; }
    @Override public void stackanvil$itemOpacity(final float opacity) { this.nativeItemOpacity = opacity; }
}
