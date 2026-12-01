/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.injection.mixin.features.screen;

import com.viaversion.viafabricplus.bedrock.screen.death.BedrockDeathScreenView;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.Hud;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * The vanilla Bedrock HUD hides its boss health grid, chat items and subtitles with {@code (not #on_new_death_screen)}
 * while the death route is open. The hearts, hunger, experience and hotbar stay visible.
 */
@Mixin(Hud.class)
public abstract class MixinBedrockDeathHud {
    @Inject(method = "extractBossOverlay", at = @At("HEAD"), cancellable = true, require = 1)
    private void hideBossBars(final GuiGraphicsExtractor graphics, final DeltaTracker delta, final CallbackInfo ci) {
        if (BedrockDeathScreenView.coversHud()) ci.cancel();
    }

    @Inject(method = "extractChat", at = @At("HEAD"), cancellable = true, require = 1)
    private void hideChat(final GuiGraphicsExtractor graphics, final DeltaTracker delta, final CallbackInfo ci) {
        if (BedrockDeathScreenView.coversHud()) ci.cancel();
    }

    @Inject(method = "extractSubtitleOverlay", at = @At("HEAD"), cancellable = true, require = 1)
    private void hideSubtitles(final GuiGraphicsExtractor graphics, final boolean deferred, final CallbackInfo ci) {
        if (BedrockDeathScreenView.coversHud()) ci.cancel();
    }
}
