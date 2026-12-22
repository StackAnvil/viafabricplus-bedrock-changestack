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

import com.viaversion.viafabricplus.bedrock.appearance.BedrockBoneAnimation;

import com.viaversion.viafabricplus.bedrock.appearance.BedrockActorAnimation;
import java.util.HashMap;
import net.pistonmaster.cubeconverter.model.GeometryQueries;
import net.pistonmaster.cubeconverter.model.GeometryQueries.Pivot;
import java.util.Map;
import net.pistonmaster.cubeconverter.model.impl.bedrock.BedrockGeometryModel;

/** Binds immutable native geometry values before any render-space conversion or animation. */
final class BedrockGeometryQueries {
    private BedrockGeometryQueries() {
    }

    static Map<String, Object> of(final BedrockGeometryModel geometry) {
        return of(geometry, Map.of());
    }

    static Map<String, Object> of(final BedrockGeometryModel geometry,
                                final Map<String, BedrockBoneAnimation.Vector> locators) {
        final var snapshot = GeometryQueries.pivots(geometry);
        final Map<String, Pivot> offsets = new HashMap<>();
        locators.forEach((name, value) -> offsets.put(name, new Pivot(value.x(), value.y(), value.z())));
        final Map<String, Pivot> locatorSnapshot = Map.copyOf(offsets);
        return Map.of("get_default_bone_pivot", (BedrockActorAnimation.Query) arguments -> GeometryQueries.pivot(snapshot, arguments),
                "get_root_locator_offset", (BedrockActorAnimation.Query) arguments -> GeometryQueries.pivot(locatorSnapshot, arguments));
    }
}
