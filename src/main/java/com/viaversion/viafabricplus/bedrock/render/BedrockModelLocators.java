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

import com.viaversion.viaversion.libs.gson.JsonElement;
import com.viaversion.viaversion.libs.gson.JsonObject;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.util.LinkedHashMap;
import java.util.Map;

/** Model-space locators converted relative to their authored bone pivots. */
final class BedrockModelLocators {
    private BedrockModelLocators() {}

    static Map<String, Locator> read(final JsonObject document, final String identifier) {
        final JsonObject model = definition(document, identifier);
        return model == null ? Map.of() : model(model, document.has("minecraft:geometry"));
    }

    private static JsonObject definition(final JsonObject document, final String identifier) {
        if (document.has("minecraft:geometry")) {
            for (final var entry : document.getAsJsonArray("minecraft:geometry")) {
                final JsonObject model = entry.getAsJsonObject();
                if (identifier.equals(model.getAsJsonObject("description").get("identifier").getAsString()))
                    return model;
            }
        } else if (document.has(identifier)) return document.getAsJsonObject(identifier);
        return null;
    }

    static Map<String, BedrockBoneAnimation.Vector> nativeOffsets(
            final JsonObject document, final String identifier) {
        final JsonObject model = definition(document, identifier);
        return model == null ? Map.of() : nativeOffsets(model);
    }

    static Map<String, BedrockBoneAnimation.Vector> nativeOffsets(final JsonObject model) {
        final Map<String, BedrockBoneAnimation.Vector> offsets = new LinkedHashMap<>();
        if (!model.has("bones")) return Map.of();
        for (final var element : model.getAsJsonArray("bones")) {
            final JsonObject bone = element.getAsJsonObject();
            if (!bone.has("locators")) continue;
            // Target 1.26.60.5 query.get_root_locator_offset (0x142cc4520) returns the locator position minus its owning
            // bone's default pivot, the field query.get_default_bone_pivot reads.
            final Vector3f pivot = vector(bone.get("pivot"));
            for (final var locator : bone.getAsJsonObject("locators").entrySet()) {
                final JsonElement value = locator.getValue();
                final Vector3f offset = vector(value.isJsonObject() ? value.getAsJsonObject().get("offset") : value).sub(pivot);
                if (locator.getKey().length() > 512 || offsets.size() >= 4096
                        || offsets.putIfAbsent(locator.getKey(), new BedrockBoneAnimation.Vector(offset.x, offset.y, offset.z)) != null)
                    throw new IllegalArgumentException("Invalid or ambiguous model locator");
            }
        }
        return Map.copyOf(offsets);
    }

    static Map<String, Locator> model(final JsonObject model) {
        return model(model, true);
    }

    static Map<String, Locator> model(final JsonObject model, final boolean modern) {
        final Map<String, Locator> locators = new LinkedHashMap<>();
        if (!model.has("bones")) return Map.of();
        for (final var entry : model.getAsJsonArray("bones")) {
            final JsonObject bone = entry.getAsJsonObject();
            if (!bone.has("locators")) continue;
            final String name = bone.get("name").getAsString();
            final Vector3f pivot = vector(bone.get("pivot"));
            for (final var location : bone.getAsJsonObject("locators").entrySet()) {
                final JsonElement value = location.getValue();
                final JsonObject properties = value.isJsonObject() ? value.getAsJsonObject() : null;
                final Vector3f offset = vector(properties == null ? value : properties.get("offset"));
                offset.sub(pivot).mul(1, -1, 1);
                final Vector3f rotation = vector(modern && properties != null ? properties.get("rotation") : null);
                final boolean ignoreScale = properties != null && properties.has("ignore_inherited_scale")
                        && properties.get("ignore_inherited_scale").getAsBoolean();
                if (location.getKey().length() > 512 || locators.size() >= 4096
                        || locators.putIfAbsent(location.getKey(), new Locator(name, offset.x, offset.y, offset.z, rotation.x, rotation.y, rotation.z, ignoreScale)) != null)
                    throw new IllegalArgumentException("Invalid or ambiguous model locator");
            }
        }
        return Map.copyOf(locators);
    }

    private static Vector3f vector(final JsonElement element) {
        if (element == null || element.isJsonNull()) return new Vector3f();
        if (!element.isJsonArray() || element.getAsJsonArray().size() != 3)
            throw new IllegalArgumentException("Invalid model locator vector");
        final var values = element.getAsJsonArray();
        final Vector3f vector = new Vector3f(values.get(0).getAsFloat(), values.get(1).getAsFloat(), values.get(2).getAsFloat());
        if (!vector.isFinite() || Math.max(Math.max(Math.abs(vector.x), Math.abs(vector.y)), Math.abs(vector.z)) > 100000)
            throw new IllegalArgumentException("Model locator exceeds coordinate limits");
        return vector;
    }

    static Matrix4f transform(final Matrix4f bone, final Locator locator) {
        final Matrix4f matrix = new Matrix4f(bone).translate(locator.x(), locator.y(), locator.z())
                .rotateZYX((float) Math.toRadians(locator.rotationZ()), (float) Math.toRadians(locator.rotationY()),
                        (float) Math.toRadians(locator.rotationX()));
        if (!locator.ignoreScale()) return matrix;
        // Native scale suppression preserves the translated attachment point and normalizes the final axes.
        final float x = length(matrix.m00(), matrix.m01(), matrix.m02());
        final float y = length(matrix.m10(), matrix.m11(), matrix.m12());
        final float z = length(matrix.m20(), matrix.m21(), matrix.m22());
        if (x == 0 || y == 0 || z == 0) return null;
        final float inverseX = 1 / x, inverseY = 1 / y, inverseZ = 1 / z;
        return matrix.m00(matrix.m00() * inverseX).m01(matrix.m01() * inverseX).m02(matrix.m02() * inverseX)
                .m10(matrix.m10() * inverseY).m11(matrix.m11() * inverseY).m12(matrix.m12() * inverseY)
                .m20(matrix.m20() * inverseZ).m21(matrix.m21() * inverseZ).m22(matrix.m22() * inverseZ);
    }

    private static float length(final float x, final float y, final float z) {
        return (float) Math.sqrt((x * x + y * y) + z * z);
    }

    record Locator(String bone, float x, float y, float z,
                   float rotationX, float rotationY, float rotationZ, boolean ignoreScale) {}
}
