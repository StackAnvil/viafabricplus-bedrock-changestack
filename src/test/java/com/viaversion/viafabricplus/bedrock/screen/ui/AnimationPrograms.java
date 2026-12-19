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

package com.viaversion.viafabricplus.bedrock.screen.ui;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

final class AnimationPrograms {
    static void attach(final JsonObject node, final JsonArray tracks, final boolean sequential) {
        final var roots = new JsonArray();
        for (int i = 0; i < tracks.size(); i++) {
            if (!sequential || i == 0) roots.add(i);
            if (sequential && i + 1 < tracks.size()) tracks.get(i).getAsJsonObject().addProperty("next_index", i + 1);
        }
        final var program = new JsonObject();
        program.add("roots", roots);
        program.add("tracks", tracks);
        node.add("animation_program", program);
    }
}
