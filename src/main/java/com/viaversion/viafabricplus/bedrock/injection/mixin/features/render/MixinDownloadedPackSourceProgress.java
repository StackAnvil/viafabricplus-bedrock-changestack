/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.injection.mixin.features.render;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.toasts.SystemToast;
import net.minecraft.client.gui.components.toasts.ToastManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * The pack download listener inside DownloadedPackSource runs on a download thread. It hands progress toast
 * updates to the render thread, but hides the toast after a successful batch directly. ToastManager is not
 * thread-safe, so that hide can throw ConcurrentModificationException while the render thread updates toasts.
 * The exception escapes the finished download, which then counts as failed. Bedrock sessions download a second
 * pack while the first toast is still visible, so hide it on the render thread like the progress updates.
 */
@Mixin(targets = "net.minecraft.client.resources.server.DownloadedPackSource$3")
public abstract class MixinDownloadedPackSourceProgress {

    @WrapOperation(method = "requestFinished", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/components/toasts/SystemToast;forceHide(Lnet/minecraft/client/gui/components/toasts/ToastManager;Lnet/minecraft/client/gui/components/toasts/SystemToast$SystemToastId;)V"))
    private void viaFabricPlusBedrock$hideOnRenderThread(final ToastManager manager, final SystemToast.SystemToastId id, final Operation<Void> original) {
        Minecraft.getInstance().execute(() -> original.call(manager, id));
    }

}
