/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.render;

import com.viaversion.viafabricplus.bedrock.appearance.BedrockActorAnimation;
import net.minecraft.client.model.Model;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;

/** Retains each controller's visibility through deferred submission of shared geometry. */
final class BedrockPlayerCostumeModel extends Model<BedrockPlayerCostumeModel.Draw> {
    private final BedrockPlayerModel player;

    BedrockPlayerCostumeModel(final PlayerModel player) {
        super(player.root(), RenderTypes::entityCutout);
        this.player = (BedrockPlayerModel) player;
    }

    @Override
    public void setupAnim(final Draw draw) {
        this.player.setupAnim(draw.state(), draw.visibility());
    }

    BedrockPlayerModel player() { return this.player; }

    record Draw(AvatarRenderState state, BedrockActorAnimation.Visibility visibility) {}
}
