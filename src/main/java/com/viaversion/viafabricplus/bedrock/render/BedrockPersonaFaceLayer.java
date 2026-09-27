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
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;

final class BedrockPersonaFaceLayer extends RenderLayer<AvatarRenderState, PlayerModel> {

    private final PlayerModel faceModel;
    private final Identifier faceTexture;

    BedrockPersonaFaceLayer(final AvatarRenderer<?> parent, final PlayerModel faceModel, final Identifier faceTexture) {
        super(parent);
        this.faceModel = faceModel;
        this.faceTexture = faceTexture;
    }

    @Override
    public void submit(final PoseStack poseStack, final SubmitNodeCollector collector, final int packedLight,
                       final AvatarRenderState state, final float yRot, final float xRot) {
        this.faceModel.setupAnim(state);
        collector.order(1).submitModel(this.faceModel, state, poseStack, RenderTypes.entityTranslucent(this.faceTexture),
            packedLight, OverlayTexture.NO_OVERLAY, state.outlineColor);
    }

}
