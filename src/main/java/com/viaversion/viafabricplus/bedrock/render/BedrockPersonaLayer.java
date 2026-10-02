/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.render;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;

final class BedrockPersonaLayer extends RenderLayer<AvatarRenderState, PlayerModel> {

    private final PlayerModel surfaceModel;
    private final Identifier surfaceTexture;
    private final Map<Boolean, RenderType> nativeMaterials = new HashMap<>();

    BedrockPersonaLayer(final AvatarRenderer<?> parent, final PlayerModel surfaceModel, final Identifier surfaceTexture) {
        super(parent);
        this.surfaceModel = surfaceModel;
        this.surfaceTexture = surfaceTexture;
    }

    @Override
    public void submit(final PoseStack poseStack, final SubmitNodeCollector collector, final int packedLight,
                       final AvatarRenderState state, final float yRot, final float xRot) {
        this.surfaceModel.setupAnim(state);
        final RenderType renderType;
        if (BedrockPlayerRenderer.usesNativeMaterial(state, !state.isInvisible, false)) {
            final boolean netherLighting = BedrockActorRenderTypes.usesNetherLighting();
            renderType = this.nativeMaterials.computeIfAbsent(netherLighting, _ -> BedrockActorRenderTypes.create(
                this.surfaceTexture, false, false, false, 1F, BedrockActorUvTransform.IDENTITY, netherLighting));
        } else {
            renderType = RenderTypes.entityTranslucent(this.surfaceTexture);
        }
        collector.order(1).submitModel(this.surfaceModel, state, poseStack, renderType,
            packedLight, OverlayTexture.NO_OVERLAY, state.outlineColor);
    }

}
