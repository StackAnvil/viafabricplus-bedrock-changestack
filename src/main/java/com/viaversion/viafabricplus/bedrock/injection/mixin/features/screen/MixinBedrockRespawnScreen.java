/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.injection.mixin.features.screen;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.viaversion.viafabricplus.bedrock.screen.death.BedrockDeathScreenUpdates;
import net.minecraft.client.gui.screens.DeathScreen;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.player.LocalPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(DeathScreen.class)
public abstract class MixinBedrockRespawnScreen {
    @WrapOperation(method = {"lambda$init$0", "lambda$handleExitToTitleScreen$0"}, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/player/LocalPlayer;respawn()V"))
    private void requestRespawn(final LocalPlayer player, final Operation<Void> original) {
        if (!BedrockDeathScreenUpdates.requestRespawn(player, (DeathScreen) (Object) this)) original.call(player);
    }

    @Inject(method = {"init", "tick"}, at = @At("TAIL"))
    private void retainPendingControls(final CallbackInfo ci) {
        if (BedrockDeathScreenUpdates.respawning((DeathScreen) (Object) this)) {
            ((DeathScreenAccess) this).bedrockDeathButtons().forEach(button -> button.active = false);
        }
    }

    @Inject(method = "lambda$init$1", at = @At("HEAD"), cancellable = true)
    private void retainPendingExit(final Button button, final CallbackInfo ci) {
        if (BedrockDeathScreenUpdates.respawning((DeathScreen) (Object) this)) ci.cancel();
    }
}
