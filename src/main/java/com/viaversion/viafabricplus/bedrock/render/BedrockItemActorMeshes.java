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

import com.viaversion.viaversion.libs.gson.JsonParser;
import com.viaversion.viafabricplus.bedrock.appearance.BedrockItemTextures;
import java.util.Map;
import net.pistonmaster.cubeconverter.model.impl.bedrock.BedrockGeometryModel;

/**
 * Flat item meshes for actors that draw items. The native in-hand item renderer extrudes the item icon one texel deep,
 * the same extrusion that attachable texture meshes use, so the icon becomes a 16 by 16 pixel voxel sheet that stands
 * upright and centered on its origin.
 */
final class BedrockItemActorMeshes {
    private static final String SOURCE = """
            {"description":{"identifier":"geometry.item_actor","texture_width":16,"texture_height":16},"bones":[
              {"name":"item","pivot":[0,0,0],"texture_meshes":[
                {"texture":"default","position":[0,0,0],"local_pivot":[8,0.5,8],"rotation":[90,0,0]}]}]}
            """;

    private BedrockItemActorMeshes() {}

    /** The extruded mesh of an icon. */
    static BedrockGeometryModel mesh(final BedrockItemTextures.Icon icon) {
        return BedrockTextureMeshes.materialize(JsonParser.parseString(SOURCE).getAsJsonObject(), icon.image(), icon.path(),
                Map.of("default", icon.path()));
    }
}
