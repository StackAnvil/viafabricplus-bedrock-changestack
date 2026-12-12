/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.injection.mixin.features.screen;

import com.viaversion.viafabricplus.bedrock.ViaFabricPlusBedrock;
import com.viaversion.viafabricplus.bedrock.input.BedrockInputPermissions;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.Hud;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Native 1.26.60.5 container screens hide the HUD, including the hotbar, while they are open. */
@Mixin(Hud.class)
public abstract class MixinBedrockContainerHud {
    @Inject(method = "extractRenderState", at = @At("HEAD"), cancellable = true, require = 1)
    private void hideHudUnderContainers(final GuiGraphicsExtractor graphics, final DeltaTracker delta, final CallbackInfo ci) {
        if (Minecraft.getInstance().gui.screen() instanceof AbstractContainerScreen<?> && BedrockInputPermissions.isBedrockConnection()
            && ViaFabricPlusBedrock.impl().settings().nativeInventoryScreens().isActive()) {
            ci.cancel();
        }
    }
}
