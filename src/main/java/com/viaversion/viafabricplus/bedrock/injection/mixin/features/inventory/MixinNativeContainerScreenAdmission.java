/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.injection.mixin.features.inventory;

import com.viaversion.viafabricplus.bedrock.screen.container.BedrockNativeContainers;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Gui.class)
public abstract class MixinNativeContainerScreenAdmission {
    @Inject(method = "setScreen", at = @At("HEAD"), cancellable = true)
    private void deferPlayerInventory(final Screen screen, final CallbackInfo ci) {
        if (!BedrockNativeContainers.admitPlayerScreen(screen)) ci.cancel();
    }

    @Inject(method = "setScreen", at = @At("RETURN"))
    private void playerInventoryLifecycle(final Screen screen, final CallbackInfo ci) {
        BedrockNativeContainers.playerScreenInstalled();
    }

    @Inject(method = "setScreen", at = @At(value = "INVOKE", target =
            "Lnet/minecraft/client/MouseHandler;resyncMousePosition()V", shift = At.Shift.AFTER))
    private void initialPointer(final Screen screen, final CallbackInfo ci) {
        BedrockNativeContainers.screenInstalled(screen);
    }
}
