/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.injection.mixin.features.render;

import com.viaversion.viafabricplus.bedrock.settings.base.FeelFeature;
import com.viaversion.viafabricplus.bedrock.hud.BedrockStatusLines;
import com.viaversion.viafabricplus.bedrock.screen.death.BedrockDeathScreenView;
import com.viaversion.viafabricplus.bedrock.screen.ui.BedrockHudOverlays;
import com.viaversion.viafabricplus.bedrock.screen.ui.NativeUiHudPolicy;
import com.viaversion.viafabricplus.bedrock.screen.ui.NativeHudPayload.Kind;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.Hud;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Hud.class)
public abstract class MixinNativeHudOverlays {
    @Inject(method = "extractRenderState", at = @At("HEAD"), cancellable = true, require = 1)
    private void underlyingHud(final GuiGraphicsExtractor graphics, final CallbackInfo ci) {
        if (Minecraft.getInstance().gui.screen() instanceof NativeUiHudPolicy screen && !screen.renderHud()) ci.cancel();
    }

    @Inject(method = "extractRenderState", at = @At("TAIL"))
    private void nativeRoot(final GuiGraphicsExtractor graphics, final CallbackInfo ci) {
        if (!((Hud) (Object) this).isHidden()) {
            if (FeelFeature.NATIVE_STATUS_LINES.enabled()) BedrockStatusLines.draw(graphics);
            BedrockHudOverlays.draw(Kind.ROOT, graphics, graphics.deltaTracker());
            // The native chat items carry (not #on_new_death_screen).
            if (!BedrockDeathScreenView.coversHud()) BedrockHudOverlays.draw(Kind.CHAT, graphics, graphics.deltaTracker());
        }
    }
    // Java's chat screen still lists the lines; Hud draws them only while chat is unfocused.
    @Inject(method = "extractChat", at = @At("HEAD"), cancellable = true, require = 1)
    private void nativeChat(final GuiGraphicsExtractor graphics, final CallbackInfo ci) {
        if (BedrockHudOverlays.occupies(Kind.CHAT)) ci.cancel();
    }
    @Inject(method = "extractTitle", at = @At("HEAD"), cancellable = true)
    private void nativeTitle(final GuiGraphicsExtractor graphics, final CallbackInfo ci) {
        if (BedrockHudOverlays.draw(Kind.TITLE, graphics, graphics.deltaTracker())) ci.cancel();
    }
    @Inject(method = "extractOverlayMessage", at = @At("HEAD"), cancellable = true)
    private void nativeActionbar(final GuiGraphicsExtractor graphics, final CallbackInfo ci) {
        if (BedrockHudOverlays.draw(Kind.ACTIONBAR, graphics, graphics.deltaTracker())) ci.cancel();
    }
    @Inject(method = "tick()V", at = @At("TAIL"))
    private void tickNativeOverlays(final CallbackInfo ci) { BedrockHudOverlays.tick(); }
}
