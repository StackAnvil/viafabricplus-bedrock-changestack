/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.render;

import java.awt.image.BufferedImage;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Function;

/** One pack-owned atlas; item appearances change uniforms without allocating more textures. */
record BedrockShieldAtlas(BufferedImage image, Map<String, Uv> sprites) {
    static BedrockShieldAtlas build(final Function<String, BufferedImage> images) {
        final var sources = new LinkedHashMap<String, BufferedImage>();
        int maxWidth = 0, maxHeight = 0;
        long area = 0;
        for (final String name : BedrockShieldPatterns.TEXTURES.values().stream().distinct().sorted().toList()) {
            final var image = images.apply("textures/entity/shield_patterns/" + name);
            if (image == null) continue;
            if (image.getWidth() < 1 || image.getHeight() < 1 || image.getWidth() > 4096 || image.getHeight() > 4096
                    || (area += (long) image.getWidth() * image.getHeight()) > 16_777_216L) return null;
            sources.put(name, image);
            maxWidth = Math.max(maxWidth, image.getWidth()); maxHeight = Math.max(maxHeight, image.getHeight());
        }
        if (!sources.containsKey("base")) return null;
        final int columns = (int) Math.ceil(Math.sqrt(sources.size())), rows = (sources.size() + columns - 1) / columns;
        final int width = powerOfTwo(columns * (maxWidth + 2)), height = powerOfTwo(rows * (maxHeight + 2));
        if (width > 4096 || height > 4096 || (long) width * height > 16_777_216L) return null;
        final var atlas = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        final Map<String, Uv> sprites = new LinkedHashMap<>();
        int index = 0;
        for (final var entry : sources.entrySet()) {
            final var image = entry.getValue();
            final int x = index % columns * (maxWidth + 2) + 1, y = index / columns * (maxHeight + 2) + 1;
            // Extrude one texel so linear sampling at an authored edge cannot read another pattern.
            for (int dy = -1; dy <= image.getHeight(); dy++) for (int dx = -1; dx <= image.getWidth(); dx++)
                atlas.setRGB(x + dx, y + dy, image.getRGB(Math.clamp(dx, 0, image.getWidth() - 1), Math.clamp(dy, 0, image.getHeight() - 1)));
            sprites.put(entry.getKey(), new Uv((float) x / width, (float) y / height,
                    (float) image.getWidth() / width, (float) image.getHeight() / height));
            index++;
        }
        return new BedrockShieldAtlas(atlas, Map.copyOf(sprites));
    }

    private static int powerOfTwo(final int value) { return Integer.highestOneBit(value - 1) << 1; }

    record Uv(float offsetU, float offsetV, float scaleU, float scaleV) {}
}
