/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.injection.mixin.features.render;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.mojang.blaze3d.vertex.PoseStack;
import com.viaversion.viafabricplus.bedrock.render.BedrockPlayerSkins;
import net.minecraft.client.renderer.FirstPersonHandsAndItemsRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.state.level.FirstPersonHandsAndItemsRenderState;
import net.minecraft.client.renderer.state.level.PlayerRenderState;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(FirstPersonHandsAndItemsRenderer.class)
public abstract class MixinBedrockFirstPersonVisibility {
    @WrapMethod(method = "submitHandsWithItems")
    private void nativeVisibility(final float partialTick, final PoseStack poses, final SubmitNodeCollector collector,
                                  final PlayerRenderState player, final FirstPersonHandsAndItemsRenderState items,
                                  final Operation<Void> original) {
        BedrockPlayerSkins.submitFirstPerson(partialTick, player.avatarRenderState, items,
                () -> original.call(partialTick, poses, collector, player, items));
    }
}
