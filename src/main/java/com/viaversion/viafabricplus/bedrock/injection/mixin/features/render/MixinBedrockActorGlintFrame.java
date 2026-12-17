/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.injection.mixin.features.render;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.viaversion.viafabricplus.bedrock.render.BedrockActorGlintFrames;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

@Mixin(GameRenderer.class)
public abstract class MixinBedrockActorGlintFrame {
    @Shadow @Final private Minecraft minecraft;

    @WrapMethod(method = "extract")
    private void viaFabricPlusBedrock$glintFrame(final DeltaTracker delta, final boolean renderLevel, final Operation<Void> original) {
        BedrockActorGlintFrames.begin(this.minecraft.options.glintSpeed().get().floatValue(),
                this.minecraft.options.glintStrength().get().floatValue());
        try {
            original.call(delta, renderLevel);
        } catch (Throwable failure) {
            BedrockActorGlintFrames.clear();
            throw failure;
        }
    }
}
