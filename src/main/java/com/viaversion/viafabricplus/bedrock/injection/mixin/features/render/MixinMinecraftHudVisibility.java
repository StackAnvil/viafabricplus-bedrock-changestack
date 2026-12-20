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

import com.viaversion.viafabricplus.bedrock.hud.BedrockHudVisibility;
import com.viaversion.viafabricplus.bedrock.hud.BedrockLocatorBar;
import com.viaversion.viafabricplus.bedrock.hud.BedrockScreenEffects;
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
        BedrockScreenEffects.HUD.clear();
        BedrockCameraFade.clear();
        BedrockCameraFov.clear();
        BedrockCameraShake.clear();
    }

}
