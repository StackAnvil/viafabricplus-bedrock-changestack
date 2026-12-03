/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.injection.mixin.features.render;

import com.viaversion.viafabricplus.bedrock.screen.ui.BedrockHudOverlays;
import com.viaversion.viafabricplus.bedrock.screen.ui.NativeHudPayload.Kind;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.toasts.ToastManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The native toast screen draws last, above the HUD and open screens, where Java draws its own toasts. It also hosts the matchmaking popup. */
@Mixin(ToastManager.class)
public abstract class MixinNativeToasts {
    @Inject(method = "extractRenderState", at = @At("TAIL"), require = 1)
    private void nativeToast(final GuiGraphicsExtractor graphics, final CallbackInfo ci) {
        BedrockHudOverlays.draw(Kind.TOAST, graphics, Minecraft.getInstance().getDeltaTracker());
        BedrockHudOverlays.draw(Kind.MATCHMAKING, graphics, Minecraft.getInstance().getDeltaTracker());
    }
}
