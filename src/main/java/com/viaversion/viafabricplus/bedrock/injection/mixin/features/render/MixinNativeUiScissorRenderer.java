/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.injection.mixin.features.render;

import com.mojang.renderpearl.api.commands.RenderPass;
import com.viaversion.viafabricplus.bedrock.screen.ui.NativeUiScissor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.render.GuiRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(GuiRenderer.class)
public abstract class MixinNativeUiScissorRenderer {
    @Inject(method = "scissorChanged", at = @At("HEAD"), cancellable = true)
    private void nativeBatch(final ScreenRectangle first, final ScreenRectangle second,
                             final CallbackInfoReturnable<Boolean> callback) {
        final var a = NativeUiScissor.from(first);
        final var b = NativeUiScissor.from(second);
        if (a != null || b != null) callback.setReturnValue(!NativeUiScissor.samePixels(a, b));
    }

    @Inject(method = "tryEnableScissor", at = @At("HEAD"), cancellable = true)
    private void nativePixels(final ScreenRectangle rectangle, final RenderPass pass, final CallbackInfoReturnable<Boolean> callback) {
        final var clip = NativeUiScissor.from(rectangle);
        if (clip == null) return;
        final var window = Minecraft.getInstance().gameRenderer.gameRenderState().windowRenderState;
        final var pixels = clip.windowPixels(window.width, window.height);
        if (pixels.width() == 0 || pixels.height() == 0) {
            callback.setReturnValue(false);
            return;
        }
        pass.enableScissor(pixels.left(), window.height - pixels.bottom(), pixels.width(), pixels.height());
        callback.setReturnValue(true);
    }
}
