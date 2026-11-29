/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.injection.mixin.features.render;

import com.viaversion.viafabricplus.bedrock.ViaFabricPlusBedrock;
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
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Comparator;

@Mixin(Hud.class)
public abstract class MixinBedrockScoreboardSidebar {
    @Shadow @Final private Minecraft minecraft;
    @Shadow @Final private static Comparator<PlayerScoreEntry> SCORE_DISPLAY_ORDER;
    @Shadow public abstract Font getFont();

    @Inject(method = "displayScoreboardSidebar", at = @At("HEAD"), cancellable = true)
    private void bedrockTitleImage(final GuiGraphicsExtractor graphics, final Objective objective, final CallbackInfo ci) {
        if (BedrockHudOverlays.draw(NativeHudPayload.Kind.SCOREBOARD, graphics, this.minecraft.getDeltaTracker())) {
            ci.cancel();
            return;
        }
        // A server pack's HUD screen owns the sidebar. The setting only selects the native layout for image titles.
        if (ViaFabricPlusBedrock.impl().settings().nativeSidebar().isActive()
                && BedrockScoreboardRenderer.render(this.minecraft, graphics, this.getFont(), objective, SCORE_DISPLAY_ORDER)) ci.cancel();
    }
}
