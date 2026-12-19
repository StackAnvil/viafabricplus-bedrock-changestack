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
