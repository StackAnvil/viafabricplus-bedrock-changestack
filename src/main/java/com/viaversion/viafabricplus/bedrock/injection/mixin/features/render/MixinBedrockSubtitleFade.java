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

import com.viaversion.viafabricplus.bedrock.input.BedrockInputPermissions;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Hud;
import net.minecraft.util.ARGB;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Hud.class)
public abstract class MixinBedrockSubtitleFade {
    @Shadow private int titleTime;
    @Shadow private int titleFadeInTime;
    @Unique private int bedrockSubtitleStart;

    @Inject(method = "setSubtitle", at = @At("TAIL"))
    private void startSubtitleFade(final CallbackInfo ci) {
        this.bedrockSubtitleStart = this.titleTime > 0 && this.titleFadeInTime > 0 && BedrockInputPermissions.isBedrockConnection()
                ? this.titleTime : 0;
    }

    @Inject(method = {"setTitle", "clearTitles"}, at = @At("HEAD"))
    private void resetSubtitleFade(final CallbackInfo ci) {
        // A subtitle staged before the title already shares its fade.
        this.bedrockSubtitleStart = 0;
    }

    @ModifyArg(method = "extractTitle", at = @At(value = "INVOKE", ordinal = 1,
            target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;textWithBackdrop(Lnet/minecraft/client/gui/Font;Lnet/minecraft/network/chat/Component;IIII)V"), index = 5)
    private int fadeLateSubtitle(final int color) {
        if (this.bedrockSubtitleStart == 0 || this.titleFadeInTime <= 0) return color;
        final float partial = Minecraft.getInstance().getDeltaTracker().getGameTimeDeltaPartialTick(false);
        final float elapsed = this.bedrockSubtitleStart - this.titleTime + partial;
        if (elapsed >= this.titleFadeInTime) return color;
        return ARGB.white(Math.clamp((int) (255 * elapsed / this.titleFadeInTime), 0, color >>> 24));
    }
}
