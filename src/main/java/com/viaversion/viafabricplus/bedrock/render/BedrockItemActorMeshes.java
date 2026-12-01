/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.render;

import com.viaversion.viaversion.libs.gson.JsonParser;
import com.viaversion.viafabricplus.bedrock.appearance.BedrockItemTextures;
import java.util.Map;
import org.cube.converter.model.impl.bedrock.BedrockGeometryModel;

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
