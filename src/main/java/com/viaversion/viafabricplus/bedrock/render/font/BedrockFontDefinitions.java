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

package com.viaversion.viafabricplus.bedrock.render.font;

import com.viaversion.viafabricplus.bedrock.render.BedrockAcceptedResources;
import java.io.IOException;
import java.util.List;
import java.util.Set;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.Resource;

/** Selects the font definitions Java loads for each font id. */
public final class BedrockFontDefinitions {
    // The converted pack replaces these Java fonts with Bedrock's default8 and ascii_sga bitmaps.
    private static final Set<Identifier> REPLACED = Set.of(Identifier.withDefaultNamespace("default"), Identifier.withDefaultNamespace("alt"));

    private BedrockFontDefinitions() {}

    /** Without Bedrock fonts, drops the converted pack's Java font replacements. Server UI fonts keep their own ids. */
    public static List<Resource> visible(final List<Resource> stack, final Identifier font, final boolean bedrockFonts) {
        if (bedrockFonts || !REPLACED.contains(font)) return stack;
        return stack.stream().filter(resource -> !converted(resource)).toList();
    }

    private static boolean converted(final Resource resource) {
        try {
            return BedrockAcceptedResources.converted(resource.source());
        } catch (final IOException | RuntimeException invalid) {
            return false;
        }
    }
}
