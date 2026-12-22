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

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import net.pistonmaster.cubeconverter.model.element.GeometryBounds;
import net.pistonmaster.cubeconverter.util.element.Vec3;
import net.pistonmaster.cubeconverter.molang.runtime.value.MutableObjectBinding;
import net.pistonmaster.cubeconverter.molang.runtime.value.NumberValue;

/** Native query.bone_aabb reads the rest-pose cube bounds of a geometry bone in model pixels. */
final class BedrockBoneBounds {
    private BedrockBoneBounds() {}

    static Map<String, MutableObjectBinding> read(final JsonObject geometry) {
        if (geometry == null || !(geometry.get("bones") instanceof JsonArray bones)) return Map.of();
        final Map<String, MutableObjectBinding> result = new HashMap<>();
        for (final JsonElement element : bones) {
            if (!element.isJsonObject()) continue;
            final JsonObject bone = element.getAsJsonObject();
            if (!bone.has("name")) continue;
            final GeometryBounds bounds = bounds(bone);
            if (bounds == null) continue;
            result.put(bone.get("name").getAsString().toLowerCase(Locale.ROOT), value(bounds));
        }
        return Map.copyOf(result);
    }

    private static GeometryBounds bounds(final JsonObject bone) {
        if (!(bone.get("cubes") instanceof JsonArray cubes) || cubes.isEmpty()) return null;
        GeometryBounds result = null;
        for (final JsonElement element : cubes) {
            if (!element.isJsonObject()) continue;
            final JsonObject cube = element.getAsJsonObject();
            final float[] origin = vector(cube.get("origin"));
            final float[] size = vector(cube.get("size"));
            if (origin == null || size == null) continue;
            final float[] inflate = inflate(cube.get("inflate"));
            if (inflate == null) continue;
            final var box = GeometryBounds.box(new Vec3(origin), new Vec3(size), new Vec3(inflate));
            result = result == null ? box : result.union(box);
        }
        return result;
    }

    private static float[] inflate(final JsonElement element) {
        if (element == null) return new float[] {0, 0, 0};
        if (element.isJsonPrimitive() && element.getAsJsonPrimitive().isNumber()) {
            final float value = element.getAsFloat();
            return new float[] {value, value, value};
        }
        return vector(element);
    }

    private static float[] vector(final JsonElement element) {
        if (element == null || !element.isJsonArray()) return null;
        final JsonArray values = element.getAsJsonArray();
        if (values.size() != 3) return null;
        final float[] result = new float[3];
        for (int axis = 0; axis < 3; axis++) {
            final JsonElement value = values.get(axis);
            if (!value.isJsonPrimitive() || !value.getAsJsonPrimitive().isNumber()) return null;
            result[axis] = value.getAsFloat();
        }
        return result;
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
