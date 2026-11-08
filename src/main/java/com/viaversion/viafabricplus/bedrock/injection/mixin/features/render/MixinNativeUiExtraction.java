/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.injection.mixin.features.render;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.viaversion.viafabricplus.bedrock.screen.ui.NativeUiGraphics;
import com.viaversion.viafabricplus.bedrock.screen.ui.NativeUiScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.state.gui.GuiRenderState;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(Gui.class)
public abstract class MixinNativeUiExtraction {
    @Shadow @Final private Minecraft minecraft;
    @Shadow @Final private GuiRenderState guiRenderState;

    @WrapOperation(method = "extractRenderState", at = @At(value = "INVOKE", target =
        "Lnet/minecraft/client/gui/screens/Screen;extractRenderStateWithTooltipAndSubtitles(Lnet/minecraft/client/gui/GuiGraphicsExtractor;IIF)V"))
    private void nativeExtraction(final Screen screen, final GuiGraphicsExtractor graphics, final int x, final int y,
                                  final float delta, final Operation<Void> original) {
        if (!(screen instanceof NativeUiScreen nativeScreen)) {
            original.call(screen, graphics, x, y, delta);
            return;
        }
        final var viewport = nativeScreen.nativeViewport();
        final var window = this.minecraft.getWindow();
        // Preserve host pointer precision until conversion to native units.
        final int nativeX = (int) viewport.pointerX(this.minecraft.mouseHandler.getScaledXPos(window));
        final int nativeY = (int) viewport.pointerY(this.minecraft.mouseHandler.getScaledYPos(window));
        original.call(screen, new NativeUiGraphics(this.minecraft, this.guiRenderState, graphics, viewport, nativeX, nativeY),
            nativeX, nativeY, delta);
    }
}
