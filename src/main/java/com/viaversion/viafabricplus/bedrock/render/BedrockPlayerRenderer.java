/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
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

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.resources.Identifier;

final class BedrockPlayerRenderer extends AvatarRenderer<AbstractClientPlayer> {

    private final Map<Boolean, RenderType> nativeMaterials = new HashMap<>();

    BedrockPlayerRenderer(final EntityRendererProvider.Context context, final PlayerModel model, final boolean slim,
                          final List<Surface> surfaces) {
        super(context, slim);
        this.model = model;
        for (final Surface surface : surfaces) {
            this.addLayer(new BedrockPersonaLayer(this, surface.model(), surface.texture()));
        }
        this.addLayer(new BedrockPlayerCostumeLayer(this));
    }

    @Override
    protected RenderType getRenderType(final AvatarRenderState state, final boolean visible, final boolean translucent, final boolean glowing) {
        if (!BedrockPlayerSkins.serverBodyVisible(state)) return null;
        if (usesNativeMaterial(state, visible, translucent)) {
            final boolean netherLighting = BedrockActorRenderTypes.usesNetherLighting();
            return this.nativeMaterials.computeIfAbsent(netherLighting, _ -> BedrockActorRenderTypes.create(
                this.getTextureLocation(state), false, false, false, 1F, BedrockActorUvTransform.IDENTITY, netherLighting));
        }
        return super.getRenderType(state, visible, translucent, glowing);
    }

    static boolean usesNativeMaterial(final AvatarRenderState state, final boolean visible, final boolean translucent) {
        return visible && !translucent && !state.isSpectator;
    }

    record Surface(PlayerModel model, Identifier texture) {
    }
}
