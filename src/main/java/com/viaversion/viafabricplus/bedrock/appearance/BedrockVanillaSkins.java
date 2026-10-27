/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.appearance;

import com.viaversion.viaversion.libs.gson.JsonObject;
import net.raphimc.viabedrock.api.resourcepack.content.ZipContent;
import net.raphimc.viabedrock.protocol.BedrockProtocol;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.UncheckedIOException;

/** Native classic skin assets, independent of the local protocol's mapping lifecycle. */
public final class BedrockVanillaSkins {
    private BedrockVanillaSkins() {}

    public static BufferedImage image(final boolean slim) {
        return Assets.CONTENT.getImage(slim ? "alex.png" : "steve.png").getImage();
    }

    /** Returns a fresh definition so model normalization cannot alter later players. */
    public static JsonObject geometry() {
        return Assets.CONTENT.getSortedJson("geometry.json");
    }

    private static final class Assets {
        private static final ZipContent CONTENT = read();

        private static ZipContent read() {
            try (final var input = BedrockProtocol.class.getResourceAsStream(
                    "/assets/viabedrock/skin_packs/vanilla.mcpack")) {
                if (input == null) throw new IOException("The bundled native skin pack is missing");
                return new ZipContent(input.readAllBytes());
            } catch (final IOException failure) {
                throw new UncheckedIOException("Could not read the bundled native skin pack", failure);
            }
        }
    }
}
