/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.injection.mixin.features.render;

import com.viaversion.viafabricplus.bedrock.injection.access.IBedrockGuiScissor;
import com.viaversion.viafabricplus.bedrock.screen.ui.NativeUiScissor;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(ScreenRectangle.class)
public abstract class MixinNativeUiScissorArea implements IBedrockGuiScissor {
    @Unique private NativeUiScissor nativeScissor;

    @Override public NativeUiScissor viaFabricPlusBedrock$scissor() { return this.nativeScissor; }
    @Override public void viaFabricPlusBedrock$scissor(final NativeUiScissor scissor) { this.nativeScissor = scissor; }
}
