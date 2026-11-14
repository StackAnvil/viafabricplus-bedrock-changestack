/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.injection.mixin.features.misc;

import com.viaversion.viafabricplus.bedrock.input.BedrockMiningInput;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Minecraft.class)
public abstract class MixinBedrockMiningInput {
    @Shadow private int missTime;

    @Inject(method = "continueAttack", at = @At("HEAD"), require = 1)
    private void reportBedrockMiningInput(final boolean attacking, final CallbackInfo ci) {
        final Minecraft client = (Minecraft) (Object) this;
        final boolean continuing = attacking && this.missTime <= 0 && client.player != null
                && !client.player.isUsingItem() && client.level != null
                && client.hitResult instanceof BlockHitResult hit && hit.getType() == HitResult.Type.BLOCK
                && !client.level.getBlockState(hit.getBlockPos()).isAir();
        BedrockMiningInput.send(continuing);
    }
}
