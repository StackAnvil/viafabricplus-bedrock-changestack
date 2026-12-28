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

package com.viaversion.viafabricplus.bedrock.appearance;

import com.google.gson.JsonObject;
import com.viaversion.viafabricplus.bedrock.json.GsonTrees;
import java.util.HashMap;
import java.util.Map;
import net.pistonmaster.cubeconverter.model.GeometryQueries;
import net.pistonmaster.cubeconverter.model.element.GeometryBounds;
import net.pistonmaster.cubeconverter.model.impl.bedrock.BedrockGeometryModel;
import net.pistonmaster.cubeconverter.molang.runtime.value.MutableObjectBinding;
import net.pistonmaster.cubeconverter.molang.runtime.value.NumberValue;
import net.pistonmaster.cubeconverter.resource.BedrockNames;

/** The resource catalog selects one geometry, including the resolved parent of a legacy model. */
final class BedrockBoneBounds {
    private BedrockBoneBounds() {}

    static Map<String, MutableObjectBinding> read(final JsonObject document) {
        if (document == null) return Map.of();
        final BedrockGeometryModel model;
        try {
            final var models = BedrockGeometryModel.fromJson(GsonTrees.toViaVersion(document).getAsJsonObject());
            if (models == null || models.isEmpty()) return Map.of();
            model = models.getFirst();
        } catch (RuntimeException invalid) {
            return Map.of();
        }
        final Map<String, MutableObjectBinding> result = new HashMap<>();
        for (final var bone : model.bones()) {
            if (bone.getCubes().isEmpty()) continue;
            result.put(BedrockNames.lowercase(bone.getName()), value(GeometryQueries.bounds(bone)));
        }
        return Map.copyOf(result);
    }

    private static MutableObjectBinding value(final GeometryBounds bounds) {
        final MutableObjectBinding result = new MutableObjectBinding();
        result.set("min", vector(bounds.minX(), bounds.minY(), bounds.minZ()));
        result.set("max", vector(bounds.maxX(), bounds.maxY(), bounds.maxZ()));
        result.block();
        return result;
    }

    private static MutableObjectBinding vector(final float x, final float y, final float z) {
        final MutableObjectBinding result = new MutableObjectBinding();
        result.set("x", NumberValue.of(x));
        result.set("y", NumberValue.of(y));
        result.set("z", NumberValue.of(z));
        result.block();
        return result;
    }
}
