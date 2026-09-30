/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.appearance;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

/** Decodes persona texture sources and their native channel masks without changing tint values. */
final class BedrockPersonaSources {
    private BedrockPersonaSources() {}

    static List<Texture> read(final BedrockPersonaAssets.Pack pack) throws IOException {
        return read(pack, source -> true);
    }

    static List<Texture> read(
            final BedrockPersonaAssets.Pack pack, final Predicate<JsonObject> include)
            throws IOException {
        final List<Texture> result = new ArrayList<>();
        try {
            for (final var entry : pack.files().entrySet()) {
                if (!entry.getKey().endsWith(".meta.json")) continue;
                if (entry.getValue().length > 2 * 1024 * 1024)
                    throw new IOException("The persona metadata is too large");
                final JsonObject metadata =
                        JsonParser.parseString(new String(entry.getValue(), StandardCharsets.UTF_8))
                                .getAsJsonObject();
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
        final ByteBuffer input = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN);
        final int id = Byte.toUnsignedInt(input.get(0));
        final int width = Short.toUnsignedInt(input.getShort(12)),
                height = Short.toUnsignedInt(input.getShort(14));
        final int depth = Byte.toUnsignedInt(input.get(16)),
                descriptor = Byte.toUnsignedInt(input.get(17));
        final long pixels = (long) width * height;
        if (input.get(1) != 0
                || input.get(2) != 2
                || (depth != 24 && depth != 32)
                || width < 1
                || height < 1
                || pixels > 4 * 1024 * 1024
                || (descriptor & 0xC0) != 0
                || 18L + id + pixels * (depth / 8) > bytes.length)
            throw new IOException("Unsupported or truncated persona tint mask");
        input.position(18 + id);
        final BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        for (int row = 0; row < height; row++)
            for (int column = 0; column < width; column++) {
                final int blue = Byte.toUnsignedInt(input.get()),
                        green = Byte.toUnsignedInt(input.get()),
                        red = Byte.toUnsignedInt(input.get());
                final int alpha = depth == 32 ? Byte.toUnsignedInt(input.get()) : 255;
                final int x = (descriptor & 0x10) != 0 ? width - column - 1 : column;
                final int y = (descriptor & 0x20) != 0 ? row : height - row - 1;
                image.setRGB(x, y, alpha << 24 | red << 16 | green << 8 | blue);
            }
        return image;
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
