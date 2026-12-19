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

import com.viaversion.viafabricplus.bedrock.settings.base.FeelFeature;
import com.viaversion.viafabricplus.bedrock.render.light.BedrockRenderingMetadata;
import com.viaversion.viafabricplus.bedrock.render.hud.BedrockScoreboardRenderer;
import com.viaversion.viafabricplus.bedrock.screen.ui.BedrockHudOverlays;
import com.viaversion.viafabricplus.bedrock.screen.ui.NativeHudPayload;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.Hud;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.PlayerScoreEntry;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Comparator;

@Mixin(Hud.class)
public abstract class MixinBedrockScoreboardSidebar {
    @Shadow @Final private Minecraft minecraft;
    @Shadow @Final private static Comparator<PlayerScoreEntry> SCORE_DISPLAY_ORDER;
    @Shadow public abstract Font getFont();

    @Inject(method = "displayScoreboardSidebar", at = @At("HEAD"), cancellable = true)
    private void bedrockTitleImage(final GuiGraphicsExtractor graphics, final Objective objective, final CallbackInfo ci) {
        if (!FeelFeature.NATIVE_SIDEBAR.enabled()) return;
        if (BedrockHudOverlays.draw(NativeHudPayload.Kind.SCOREBOARD, graphics, this.minecraft.getDeltaTracker())) {
            ci.cancel();
            return;
        }
        if (BedrockScoreboardRenderer.render(this.minecraft, graphics, this.getFont(), objective, SCORE_DISPLAY_ORDER)) ci.cancel();
    }

    // Hud asks for the 0.3 row background first and the 0.4 title background second.
    @ModifyArg(method = "displayScoreboardSidebar", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/Options;getBackgroundColor(F)I", ordinal = 0))
    private float bedrockBodyOpacity(final float opacity) {
        return this.nativeSidebar() ? BedrockScoreboardRenderer.BODY_OPACITY : opacity;
    }

    @ModifyArg(method = "displayScoreboardSidebar", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/Options;getBackgroundColor(F)I", ordinal = 1))
    private float bedrockTitleOpacity(final float opacity) {
        return this.nativeSidebar() ? BedrockScoreboardRenderer.TITLE_OPACITY : opacity;
    }

    private boolean nativeSidebar() {
        return BedrockRenderingMetadata.active() && FeelFeature.NATIVE_SIDEBAR.enabled();
    }
}
