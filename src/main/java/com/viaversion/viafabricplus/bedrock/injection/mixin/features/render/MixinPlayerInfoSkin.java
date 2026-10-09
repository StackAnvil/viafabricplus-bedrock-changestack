/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.injection.mixin.features.render;

import com.viaversion.viafabricplus.bedrock.render.BedrockPlayerSkins;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.world.entity.player.PlayerSkin;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Share installed native appearances with the tab list and mods that read player profiles. */
@Mixin(PlayerInfo.class)
public abstract class MixinPlayerInfoSkin {
    @Inject(method = "getSkin", at = @At("RETURN"), cancellable = true)
    private void nativeProfileSkin(final CallbackInfoReturnable<PlayerSkin> result) {
        final PlayerInfo player = (PlayerInfo) (Object) this;
        result.setReturnValue(BedrockPlayerSkins.skin(player.getProfile().id(), result.getReturnValue()));
    }
}
