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

import net.pistonmaster.cubeconverter.resource.TgaTexture;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Predicate;

/** Decodes persona texture sources and their native channel masks without changing tint values. */
final class BedrockPersonaSources {
    private BedrockPersonaSources() {}

    static List<JsonObject> metadata(final BedrockMarketplaceAssets.Pack pack) throws IOException {
        final List<JsonObject> result = new ArrayList<>();
        try {
            for (final var entry : pack.files().entrySet()) {
                if (!entry.getKey().endsWith(".meta.json")) continue;
                if (entry.getValue().length > 2 * 1024 * 1024)
                    throw new IOException("The persona metadata is too large");
                result.add(
                        JsonParser.parseString(new String(entry.getValue(), StandardCharsets.UTF_8))
                                .getAsJsonObject());
            }
            return List.copyOf(result);
        } catch (RuntimeException invalid) {
            throw new IOException("Invalid persona metadata", invalid);
        }
    }

    static int order(final String type) throws IOException {
        if (!type.startsWith("persona_"))
            throw new IOException("A texture has an unknown persona piece type");
        final String name =
                "persona_hand".equals(type)
                        ? "hands"
                        : type.substring("persona_".length()).replace("_", "");
        for (final var value :
                net.raphimc.viabedrock.protocol.data.enums.bedrock.generated.persona_PieceType
                        .values())
            if (value.name().replace("_", "").equalsIgnoreCase(name)) return value.getValue();
        throw new IOException("A texture has an unknown persona piece type");
    }





    static List<Texture> read(final BedrockMarketplaceAssets.Pack pack) throws IOException {
        return read(pack, source -> true);
    }



    static Map<String, JsonObject> geometries(final BedrockMarketplaceAssets.Pack pack)
            throws IOException {
        final Map<String, JsonObject> result = new LinkedHashMap<>();
        try {
            for (final var file : pack.files().entrySet()) {
                if (!file.getKey().endsWith(".geometry.json")) continue;
                final JsonObject json =
                        JsonParser.parseString(new String(file.getValue(), StandardCharsets.UTF_8))
                                .getAsJsonObject();
                omitNullFields(json);
                if (json.has("minecraft:geometry")) {
                    for (final var entry : json.getAsJsonArray("minecraft:geometry")) {
                        final JsonObject geometry = entry.getAsJsonObject();
                        final String name =
                                geometry.getAsJsonObject("description")
                                        .get("identifier")
                                        .getAsString();
                        if (result.putIfAbsent(name, geometry) != null)
                            throw new IOException("A persona geometry name is ambiguous");
                    }
                } else {
                    for (final var entry : json.entrySet())
                        if (entry.getKey().startsWith("geometry.")
                                && result.putIfAbsent(
                                                entry.getKey(), entry.getValue().getAsJsonObject())
                                        != null)
                            throw new IOException("A persona geometry name is ambiguous");
                }
            }
            return Map.copyOf(result);
        } catch (RuntimeException invalid) {
            throw new IOException("Invalid persona geometry", invalid);
        }
    }

    // Native exports write absent optional transforms as null. Bedrock geometry omits them.
    private static void omitNullFields(final JsonElement element) {
        if (element.isJsonObject()) {
            final var entries = element.getAsJsonObject().entrySet().iterator();
            while (entries.hasNext()) {
                final var entry = entries.next();
                if (entry.getValue().isJsonNull()) entries.remove();
                else omitNullFields(entry.getValue());
            }
        } else if (element.isJsonArray()) {
            element.getAsJsonArray().forEach(BedrockPersonaSources::omitNullFields);
        }
    }

    static List<Texture> read(
            final BedrockMarketplaceAssets.Pack pack, final Predicate<JsonObject> include)
            throws IOException {
        final List<Texture> result = new ArrayList<>();
        try {
            for (final JsonObject metadata : metadata(pack)) {
                for (final String group : List.of("texture_sources", "geometry_sources")) {
                    if (!metadata.has(group)) continue;
                    for (final var element : metadata.getAsJsonArray(group)) {
                        final JsonObject source = element.getAsJsonObject();
                        if (!source.has("texture") || !include.test(source)) continue;
                        final String path = source.get("texture").getAsString();
                        BedrockBuiltinAssets.validPath(path);
                        final BufferedImage image =
                                BedrockPersonaAnimations.image(pack.files().get(path));
                        BufferedImage tint = null;
                        if (source.has("tint_map")) {
                            final String mask = source.get("tint_map").getAsString();
                            BedrockBuiltinAssets.validPath(mask);
                            tint = tga(pack.files().get(mask));
                            if (tint.getWidth() != image.getWidth()
                                    || tint.getHeight() != image.getHeight())
                                throw new IOException(
                                        "The persona tint mask has different dimensions");
                        }
                        final boolean animated =
                                source.has("animated") && source.get("animated").getAsBoolean();
                        final int frames = animated ? source.get("frames").getAsInt() : 1;
                        if (frames < 1 || frames > 256 || image.getHeight() % frames != 0)
                            throw new IOException("Invalid persona source frame count");
                        result.add(
                                new Texture(
                                        source.deepCopy(),
                                        metadata.deepCopy(),
                                        image,
                                        tint,
                                        frames));
                    }
                }
            }
            return List.copyOf(result);
        } catch (RuntimeException invalid) {
            throw new IOException("Invalid persona texture source", invalid);
        }
    }

    static BufferedImage tga(final byte[] bytes) throws IOException {
        if (bytes == null || bytes.length < 18 || bytes.length > 8 * 1024 * 1024)
            throw new IOException("The persona tint mask is missing or too large");
        final int type = Byte.toUnsignedInt(bytes[2]);
        final int depth = Byte.toUnsignedInt(bytes[16]);
        if (bytes[1] != 0 || (type != 2 && type != 10) || (depth != 24 && depth != 32))
            throw new IOException("Unsupported persona texture map");
        try {
            final var texture = TgaTexture.read(bytes, 4L * 1024 * 1024);
            final var image = new BufferedImage(texture.width(), texture.height(), BufferedImage.TYPE_INT_ARGB);
            image.setRGB(0, 0, texture.width(), texture.height(), texture.argb(), 0, texture.width());
            return image;
        } catch (IllegalArgumentException invalid) {
            throw new IOException("Invalid persona texture map", invalid);
        }
    }

    record Texture(
            JsonObject source,
            JsonObject metadata,
            BufferedImage image,
            BufferedImage tintMap,
            int frames) {
        boolean face() {
            return source.has("use_face_uv") && source.get("use_face_uv").getAsBoolean();
        }
    }
}
