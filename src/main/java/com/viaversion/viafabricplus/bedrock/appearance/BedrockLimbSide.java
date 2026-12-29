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

import net.pistonmaster.stackanvil.persona.LimbSide;

import java.io.IOException;

/** Native recipe side flags for owned, free, and built-in arms and legs. */
public enum BedrockLimbSide {
    LEFT, RIGHT, BOTH;

    private LimbSide side() {
        return LimbSide.valueOf(this.name());
    }

    public int mask() { return this.side().mask(); }

    public static BedrockLimbSide fromRecipe(final String id) {
        return valueOf(LimbSide.fromRecipe(id).name());
    }

    static boolean supportsSides(final String id) { return LimbSide.supportsSides(id); }

    public String recipe(final String id) throws IOException { return this.side().recipe(id); }

    public String packetType(final String category) { return this.side().packetType(category); }

    static BedrockLimbSide fromMask(final int mask) { return valueOf(LimbSide.fromMask(mask).name()); }
}
