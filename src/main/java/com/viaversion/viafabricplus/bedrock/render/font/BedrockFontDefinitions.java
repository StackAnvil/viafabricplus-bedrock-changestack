/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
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
