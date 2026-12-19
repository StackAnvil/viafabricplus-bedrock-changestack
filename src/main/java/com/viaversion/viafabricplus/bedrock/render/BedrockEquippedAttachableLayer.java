/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2021-2026 the original authors
 *                         - Florian Reuth <git@florianreuth.de>
 *                         - RK_01/RaphiMC
 * Copyright (C) 2023-2026 ViaVersion and contributors
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>.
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
