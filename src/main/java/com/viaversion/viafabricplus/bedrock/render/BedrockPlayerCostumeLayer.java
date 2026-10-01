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
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;

final class BedrockPlayerCostumeLayer extends RenderLayer<AvatarRenderState, PlayerModel> {
    BedrockPlayerCostumeLayer(final AvatarRenderer<?> parent) {
        super(parent);
    }

    @Override
    public void submit(final PoseStack poses, final SubmitNodeCollector collector, final int light,
                       final AvatarRenderState state, final float yaw, final float pitch) {
        for (final var surface : BedrockPlayerSkins.costumes(state)) {
            surface.model().setupAnim(state);
            collector.order(1).submitModel(surface.model(), state, poses,
                    surface.cutout() ? RenderTypes.entityCutout(surface.texture()) : RenderTypes.entityTranslucent(surface.texture()),
                    light, OverlayTexture.NO_OVERLAY, state.outlineColor);
        }
    }
}
