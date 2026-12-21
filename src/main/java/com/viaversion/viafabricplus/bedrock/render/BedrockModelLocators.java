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
import org.cube.converter.model.element.BoneGeometry;
import org.cube.converter.model.impl.bedrock.BedrockGeometryModel;
import org.cube.converter.util.element.Position3V;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.util.LinkedHashMap;
import java.util.Map;

/** Model-space locators converted relative to their authored bone pivots. */
final class BedrockModelLocators {
    private BedrockModelLocators() {}

    static Map<String, BedrockBoneAnimation.Vector> nativeOffsets(
            final Map<String, Locator> locators) {
        // query.get_root_locator_offset uses the same pivot-relative position in Bedrock coordinates.
        final Map<String, BedrockBoneAnimation.Vector> offsets = new LinkedHashMap<>();
        locators.forEach((key, value) -> offsets.put(key, new BedrockBoneAnimation.Vector(value.x(), -value.y(), value.z())));
        return Map.copyOf(offsets);
    }

    static Map<String, Locator> model(final BedrockGeometryModel model, final boolean modern) {
        final Map<String, Locator> locators = new LinkedHashMap<>();
        for (final var bone : model.getParents()) {
            add(locators, bone.getName(), bone.getPivot(), bone.getGeometry(), modern);
        }
        return Map.copyOf(locators);
    }

    static Map<String, Locator> model(final JsonObject model, final boolean modern) {
        final Map<String, Locator> locators = new LinkedHashMap<>();
        if (!model.has("bones")) return Map.of();
        for (final var entry : model.getAsJsonArray("bones")) {
            final JsonObject bone = entry.getAsJsonObject();
            if (!bone.has("locators")) continue;
            // The pack index also accepts partial models without a texture description.
            checkLength(bone.get("pivot"));
            final var authored = bone.getAsJsonObject("locators");
            if (authored.size() > 4096 - locators.size()) throw new IllegalArgumentException("Too many model locators");
            for (final var value : authored.asMap().values()) {
                if (value instanceof JsonObject locator) {
                    checkLength(locator.get("offset"));
                    if (modern) checkLength(locator.get("rotation"));
                } else {
                    checkLength(value);
                }
            }
            final JsonObject fields = new JsonObject();
            fields.add("locators", authored);
            final BoneGeometry geometry = new BoneGeometry();
            geometry.read(fields);
            add(locators, bone.get("name").getAsString(), new Position3V(bone.getAsJsonArray("pivot")), geometry, modern);
        }
        return Map.copyOf(locators);
    }

    private static void add(final Map<String, Locator> locators, final String name, final Position3V pivot,
                            final BoneGeometry geometry, final boolean modern) {
        for (final var entry : geometry.locators().entrySet()) {
            final var locator = entry.getValue();
            final Vector3f offset = vector(locator.offset()).sub(vector(pivot));
            final Vector3f rotation = modern ? vector(locator.rotation()) : new Vector3f();
            if (entry.getKey().length() > 512 || locators.size() >= 4096
                    || locators.putIfAbsent(entry.getKey(), new Locator(name, offset.x, -offset.y, offset.z,
                    rotation.x, rotation.y, rotation.z, locator.ignoreInheritedScale())) != null)
                throw new IllegalArgumentException("Invalid or ambiguous model locator");
        }
    }

    private static void checkLength(final JsonElement value) {
        if (value != null && (!value.isJsonArray() || value.getAsJsonArray().size() != 3))
            throw new IllegalArgumentException("Invalid model locator vector");
    }

    private static Vector3f vector(final Position3V position) {
        final Vector3f vector = new Vector3f(position.getX(), position.getY(), position.getZ());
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
