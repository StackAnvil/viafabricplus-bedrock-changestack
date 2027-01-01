/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2021-2026 the original authors
 *                         - Florian Reuth <git@florianreuth.de>
 *                         - RK_01/RaphiMC
 * Copyright (C) 2023-2026 ViaVersion and contributors
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>.
 */

package com.viaversion.viafabricplus.bedrock.injection.mixin.features.render;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.viaversion.viafabricplus.bedrock.render.BedrockNativeResourceTransport;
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
        if (BedrockNativeResourceTransport.active()) {
            Minecraft.getInstance().execute(() -> original.call(manager, id));
        } else {
            original.call(manager, id);
        }
    }

}
