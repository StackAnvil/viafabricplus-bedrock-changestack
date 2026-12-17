/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.injection.mixin.features.render;

import com.viaversion.viafabricplus.bedrock.injection.access.IBedrockGuiItemStyle;
import com.viaversion.viafabricplus.bedrock.screen.container.NativeInventoryItemStyle;
import net.minecraft.client.renderer.state.gui.GuiItemRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(GuiItemRenderState.class)
public abstract class MixinNativeGuiItemState implements IBedrockGuiItemStyle {
    @Unique private NativeInventoryItemStyle nativeItemStyle = NativeInventoryItemStyle.NORMAL;

    @Override public NativeInventoryItemStyle viaFabricPlusBedrock$itemStyle() { return this.nativeItemStyle; }
    @Override public void viaFabricPlusBedrock$itemStyle(final NativeInventoryItemStyle style) { this.nativeItemStyle = style; }
}
