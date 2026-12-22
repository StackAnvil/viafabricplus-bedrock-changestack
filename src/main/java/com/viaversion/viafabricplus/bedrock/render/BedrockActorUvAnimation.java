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
import net.pistonmaster.cubeconverter.data.bedrock.controller.BedrockRenderController;

/** Render-controller UV expressions share the sampled actor's variable scope. */
record BedrockActorUvAnimation(String offsetU, String offsetV, String scaleU, String scaleV) {
    static BedrockActorUvAnimation compile(final BedrockRenderController.UvAnimation animation) {
        return new BedrockActorUvAnimation(animation.offsetU(), animation.offsetV(), animation.scaleU(), animation.scaleV());
    }

    BedrockActorUvTransform evaluate(final BedrockActorAnimation.Playback playback) {
        return new BedrockActorUvTransform(playback.expression(this.offsetU, 0F), playback.expression(this.offsetV, 0F),
                playback.expression(this.scaleU, 1F), playback.expression(this.scaleV, 1F));
    }
}
