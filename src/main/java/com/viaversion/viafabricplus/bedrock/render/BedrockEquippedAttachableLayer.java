/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.render;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;

/** Submits the immutable equipped selection alongside the owner model's current pose. */
public final class BedrockEquippedAttachableLayer extends RenderLayer<AvatarRenderState, PlayerModel> {
    public BedrockEquippedAttachableLayer(final AvatarRenderer<?> parent) {
        super(parent);
    }

    @Override
    public void submit(final PoseStack poses, final SubmitNodeCollector collector, final int light,
                       final AvatarRenderState state, final float yaw, final float pitch) {
        if (!(state instanceof BedrockPlayerAttachables.State nativeState) || state.isSpectator) return;
        final var owner = BedrockPlayerSkins.equipmentOwner(state, this.getParentModel());
        final var deformations = BedrockAnimatedModel.deformations(owner);
        for (final var surface : nativeState.bedrockAttachables()) {
            collector.order(1).submitModel(surface.model(),
                    new BedrockPlayerAttachables.Draw(deformations, BedrockAnimatedModel.boneMatrices(owner),
                            surface.bindings(), surface.selection(), surface.pose()), poses,
                    BedrockActorRenderTypes.forPlayer(surface.renderType()), BedrockActorRenderTypes.lightCoords(light, surface.selection().ignoreLighting()),
                    OverlayTexture.NO_OVERLAY, state.outlineColor);
        }
    }
}
