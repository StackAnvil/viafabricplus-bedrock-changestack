/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.injection.mixin.features.input;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.viaversion.viafabricplus.bedrock.input.BedrockBlockUse;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Minecraft.class)
public abstract class MixinBlockUseControl {
    @Shadow protected abstract void pick(float partialTick);
    @Shadow protected abstract void startUseItem();
    @Inject(method = "startUseItem", at = @At("HEAD"))
    private void beginBlockUse(final CallbackInfo ci) {
        BedrockBlockUse.begin();
    }

    @Inject(method = "startUseItem", at = @At("RETURN"))
    private void retainNativeRepeatDelay(final CallbackInfo ci) {
        BedrockBlockUse.attempted();
    }

    @ModifyExpressionValue(method = "handleKeybinds", at = @At(value = "FIELD",
        target = "Lnet/minecraft/client/Minecraft;rightClickDelay:I"))
    private int repeatHeldPlacementFromFrames(final int original) {
        return BedrockBlockUse.repeatsFromFrames() ? 1 : original;
    }

    @Inject(method = "runTick", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/client/MouseHandler;handleAccumulatedMovement()V", shift = At.Shift.AFTER))
    private void repeatAfterCameraInput(final boolean renderLevel, final CallbackInfo ci) {
        BedrockBlockUse.refresh();
        final var player = ((Minecraft) (Object) this).player;
        if (player != null && !player.isUsingItem() && BedrockBlockUse.frameReady()) {
            this.pick(1F);
            this.startUseItem();
        }
    }

    @Inject(method = "disconnect(Lnet/minecraft/client/gui/screens/Screen;ZZ)V", at = @At("HEAD"))
    private void releaseBeforeDisconnect(final Screen screen, final boolean transferring, final boolean skipSaving, final CallbackInfo ci) {
        BedrockBlockUse.release();
    }
}
