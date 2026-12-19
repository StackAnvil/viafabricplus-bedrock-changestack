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

package com.viaversion.viafabricplus.bedrock.injection.mixin.features.screen;

import com.viaversion.viafabricplus.bedrock.settings.base.FeelFeature;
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
            && FeelFeature.NATIVE_INVENTORY_SCREENS.enabled()) ci.cancel();
    }
}
