/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.injection.mixin.features.screen;

import com.viaversion.viafabricplus.bedrock.ViaFabricPlusBedrock;
import com.viaversion.viafabricplus.bedrock.input.BedrockInputPermissions;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Native 1.26.60.5 container screens draw over the undimmed world. Java's in-game screens darken it first, which the
 * Java-presented workstation screens (anvil, grindstone, loom, stonecutter and others) still did on Bedrock sessions.
 */
@Mixin(Screen.class)
public abstract class MixinBedrockContainerBackdrop {
    @Inject(method = "extractTransparentBackground", at = @At("HEAD"), cancellable = true, require = 1)
    private void keepWorldUndimmed(final GuiGraphicsExtractor graphics, final CallbackInfo ci) {
        if ((Object) this instanceof AbstractContainerScreen<?> && BedrockInputPermissions.isBedrockConnection()
            && ViaFabricPlusBedrock.impl().settings().nativeInventoryScreens().isActive()) ci.cancel();
    }
}
