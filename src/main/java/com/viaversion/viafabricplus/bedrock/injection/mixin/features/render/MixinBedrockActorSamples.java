/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.injection.mixin.features.render;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.mojang.blaze3d.vertex.PoseStack;
import com.viaversion.viafabricplus.bedrock.render.BedrockEntityRenderer;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.state.level.LevelRenderState;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(LevelRenderer.class)
public abstract class MixinBedrockActorSamples {
    @WrapMethod(method = "submitEntities")
    private void sampleActorsTogether(final PoseStack poses, final LevelRenderState state, final SubmitNodeCollector nodes,
                                      final Operation<Void> original) {
        BedrockEntityRenderer.sampleTogether(state.entityRenderStates, state.cameraRenderState);
        try {
            original.call(poses, state, nodes);
        } finally {
            BedrockEntityRenderer.clearSamples(state.entityRenderStates);
        }
    }
}
