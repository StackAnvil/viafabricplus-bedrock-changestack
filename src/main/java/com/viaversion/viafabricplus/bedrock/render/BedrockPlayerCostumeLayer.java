/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.render;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;

final class BedrockPlayerCostumeLayer extends RenderLayer<AvatarRenderState, PlayerModel> {
    BedrockPlayerCostumeLayer(final AvatarRenderer<?> parent) {
        super(parent);
    }

    @Override
    public void submit(final PoseStack poses, final SubmitNodeCollector collector, final int light,
                       final AvatarRenderState state, final float yaw, final float pitch) {
        for (final var surface : BedrockPlayerSkins.costumes(state)) {
            final var draw = new BedrockPlayerCostumeModel.Draw(state, surface.visibility());
            surface.model().setupAnim(draw);
            collector.order(1).submitModel(surface.model(), draw, poses,
                    BedrockActorRenderTypes.forPlayer(surface.renderType()),
                    BedrockActorRenderTypes.lightCoords(light, surface.ignoreLighting()), OverlayTexture.NO_OVERLAY, state.outlineColor);
        }
    }
}
