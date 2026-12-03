/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.injection.mixin.features.block;

import com.viaversion.viafabricplus.bedrock.injection.access.IBedrockStructureBlockSettings;
import net.minecraft.world.level.block.entity.StructureBlockEntity;
import net.minecraft.world.level.storage.ValueInput;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(StructureBlockEntity.class)
public abstract class MixinBedrockStructureBlockSettings implements IBedrockStructureBlockSettings {
    @Unique private boolean viaFabricPlusBedrock$removeBlocks;
    @Unique private int viaFabricPlusBedrock$redstoneSaveMode;
    @Unique private int viaFabricPlusBedrock$animationMode;
    @Unique private float viaFabricPlusBedrock$animationSeconds;

    @Inject(method = "loadAdditional", at = @At("TAIL"))
    private void retainNativeSettings(final ValueInput input, final CallbackInfo ci) {
        this.viaFabricPlusBedrock$removeBlocks = input.getBooleanOr("removeBlocks", false);
        this.viaFabricPlusBedrock$redstoneSaveMode = Math.clamp(input.getIntOr("redstoneSaveMode", 0), 0, 1);
        this.viaFabricPlusBedrock$animationMode = Math.clamp(input.getIntOr("animationMode", 0), 0, 2);
        this.viaFabricPlusBedrock$animationSeconds = Math.max(0F, input.getFloatOr("animationSeconds", 0F));
    }

    @Override public boolean viaFabricPlusBedrock$removeBlocks() { return this.viaFabricPlusBedrock$removeBlocks; }
    @Override public int viaFabricPlusBedrock$redstoneSaveMode() { return this.viaFabricPlusBedrock$redstoneSaveMode; }
    @Override public int viaFabricPlusBedrock$animationMode() { return this.viaFabricPlusBedrock$animationMode; }
    @Override public float viaFabricPlusBedrock$animationSeconds() { return this.viaFabricPlusBedrock$animationSeconds; }
}
