/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.injection.mixin.features.render;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.viaversion.viafabricplus.bedrock.render.BedrockAvatarFrames;
import com.viaversion.viafabricplus.bedrock.render.BedrockPlayerSkins;
import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.extract.LevelExtractor;
import net.minecraft.client.renderer.state.level.LevelRenderState;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(LevelExtractor.class)
public abstract class MixinBedrockAvatarFrames {
    @WrapMethod(method = "extractVisibleEntities")
    private void sampleAvatarsTogether(final Camera camera, final Frustum frustum, final DeltaTracker delta,
                                       final LevelRenderState state, final Operation<Void> original) {
        BedrockAvatarFrames.begin();
        try {
            original.call(camera, frustum, delta, state);
        } finally {
            final var client = Minecraft.getInstance();
            final var player = state.playerRenderState;
            BedrockAvatarFrames.end(client.player == null ? null : client.player.getUUID(), () ->
                    // The hands draw only in first person outside spectator mode, with the camera entity's partial tick.
                    player.hasPlayer && player.avatarRenderState != null && client.options.getCameraType().isFirstPerson()
                            && client.player != null && !client.player.isSpectator()
                            ? BedrockPlayerSkins.prepareFirstPerson(player.avatarRenderState, player.firstPersonHandsAndItems,
                                    state.cameraRenderState.cameraEntityPartialTicks)
                            : null);
        }
    }
}
