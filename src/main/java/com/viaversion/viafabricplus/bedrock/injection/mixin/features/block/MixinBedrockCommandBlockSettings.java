/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.injection.mixin.features.block;

import com.viaversion.viafabricplus.bedrock.injection.access.IBedrockCommandBlockSettings;
import net.minecraft.world.level.block.entity.CommandBlockEntity;
import net.minecraft.world.level.storage.ValueInput;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(CommandBlockEntity.class)
public abstract class MixinBedrockCommandBlockSettings implements IBedrockCommandBlockSettings {
    @Unique private int viaFabricPlusBedrock$tickDelay;
    @Unique private boolean viaFabricPlusBedrock$executeOnFirstTick;

    @Inject(method = "loadAdditional", at = @At("TAIL"))
    private void retainNativeSettings(final ValueInput input, final CallbackInfo ci) {
        this.viaFabricPlusBedrock$tickDelay = Math.max(0, input.getIntOr("TickDelay", 0));
        this.viaFabricPlusBedrock$executeOnFirstTick = input.getBooleanOr("ExecuteOnFirstTick", false);
    }

    @Override public int viaFabricPlusBedrock$tickDelay() { return this.viaFabricPlusBedrock$tickDelay; }
    @Override public boolean viaFabricPlusBedrock$executeOnFirstTick() { return this.viaFabricPlusBedrock$executeOnFirstTick; }
}
