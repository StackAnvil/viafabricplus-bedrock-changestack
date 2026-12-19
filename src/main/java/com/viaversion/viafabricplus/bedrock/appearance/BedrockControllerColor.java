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

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

/** A render controller's per-surface color: four Molang expressions, defaulting to opaque white. */
record BedrockControllerColor(String red, String green, String blue, String alpha) {
    static final BedrockControllerColor WHITE = new BedrockControllerColor("1", "1", "1", "1");

    static BedrockControllerColor read(final JsonObject color) {
        if (color == null) return WHITE;
        return new BedrockControllerColor(component(color, "red", "r"), component(color, "green", "g"),
                component(color, "blue", "b"), component(color, "alpha", "a"));
    }

    private static String component(final JsonObject color, final String name, final String alias) {
        final JsonElement value = color.has(name) ? color.get(name) : color.get(alias);
        if (value == null) return "1";
        if (!value.isJsonPrimitive()) {
            throw new IllegalArgumentException("Render controller color." + name + " must be a Molang expression");
        }
        final String expression = value.getAsString();
        // "this" keeps the controller's current color, which is white before any damage tint.
        return "this".equals(expression) ? "1" : expression;
    }
}
