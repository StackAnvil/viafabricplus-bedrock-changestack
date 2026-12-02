/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.injection.mixin.features.screen;

import com.viaversion.viafabricplus.bedrock.input.BedrockInputPermissions;
import net.minecraft.world.inventory.AnvilMenu;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * On a Bedrock connection, ViaBedrock fills the anvil result and level cost with the native client's rules. Java's own
 * client-side computation uses Java's rules and would overwrite them on every slot change.
 */
@Mixin(AnvilMenu.class)
public abstract class MixinBedrockAnvilResult {
    @Inject(method = "createResult", at = @At("HEAD"), cancellable = true, require = 1)
    private void keepBedrockResult(final CallbackInfo ci) {
        if (BedrockInputPermissions.isBedrockConnection()) ci.cancel();
    }
}
