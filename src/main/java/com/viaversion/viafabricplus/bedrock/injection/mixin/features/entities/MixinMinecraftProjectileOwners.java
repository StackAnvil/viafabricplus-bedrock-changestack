/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.injection.mixin.features.entities;

import com.viaversion.viafabricplus.bedrock.render.BedrockProjectileOwners;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Minecraft.class)
public abstract class MixinMinecraftProjectileOwners {
    @Inject(method = "setLevel", at = @At("HEAD"))
    private void discardPreviousWorldOwners(final ClientLevel level, final CallbackInfo ci) {
        if (((Minecraft) (Object) this).level != level) {
            BedrockProjectileOwners.clear();
        }
    }
}
