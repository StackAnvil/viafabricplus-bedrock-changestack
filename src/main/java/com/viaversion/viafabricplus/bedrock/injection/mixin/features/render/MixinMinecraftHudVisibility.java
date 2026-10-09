/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.injection.mixin.features.render;

import com.viaversion.viafabricplus.bedrock.hud.BedrockHudVisibility;
import com.viaversion.viafabricplus.bedrock.hud.BedrockLocatorBar;
import com.viaversion.viafabricplus.bedrock.camera.BedrockCameraFade;
import com.viaversion.viafabricplus.bedrock.camera.BedrockCameraFov;
import com.viaversion.viafabricplus.bedrock.camera.BedrockCameraShake;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Minecraft.class)
public abstract class MixinMinecraftHudVisibility {

    @Inject(method = "disconnect(Lnet/minecraft/client/gui/screens/Screen;ZZ)V", at = @At("HEAD"))
    private void clearHud(final Screen screen, final boolean transferring, final boolean skipSaving, final CallbackInfo ci) {
        BedrockHudVisibility.clear();
        BedrockLocatorBar.clear();
        BedrockCameraFade.clear();
        BedrockCameraFov.clear();
        BedrockCameraShake.clear();
    }

}
