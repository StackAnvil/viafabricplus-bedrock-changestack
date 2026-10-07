/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.screen.form;

import com.google.gson.JsonElement;
import java.util.ArrayList;
import java.util.List;

/** Produces the native image component's ordered, signed destination and source regions. */
final class BedrockFormImageRegions {
    private static final int[][] ORDER = {{0, 0}, {2, 0}, {0, 2}, {2, 2}, {0, 1}, {1, 0}, {2, 1}, {1, 2}, {1, 1}};

    private BedrockFormImageRegions() {}

    static List<Region> regions(final BedrockFormScene.Node node, final BedrockFormLayout.Rect bounds,
                                final int textureWidth, final int textureHeight) {
        final float u = BedrockFormLayout.vector(node, "uv", 0, 0), v = BedrockFormLayout.vector(node, "uv", 1, 0);
        final float sourceWidth = BedrockFormLayout.vector(node, "uv_size", 0, textureWidth);
        final float sourceHeight = BedrockFormLayout.vector(node, "uv_size", 1, textureHeight);
        if (sourceWidth <= 0 || sourceHeight <= 0) return List.of();
        float width = bounds.width(), height = bounds.height();
        if (node.flag("keep_ratio", false)) {
            final float scale = Math.min(width / sourceWidth, height / sourceHeight);
            width = sourceWidth * scale;
            height = sourceHeight * scale;
        }
        final float x = bounds.x() + (bounds.width() - width) / 2;
        final float y = bounds.y() + (bounds.height() - height) / 2;
        final JsonElement slice = node.properties().get(node.properties().has("nine_slice") ? "nine_slice" : "nineslice_size");
        if (slice == null) return List.of(new Region(x, y, x + width, y + height, u, v, u + sourceWidth, v + sourceHeight));
        final float[] sides = new float[4];
        if (slice.isJsonArray() && slice.getAsJsonArray().size() == 4) {
            for (int i = 0; i < 4; i++) sides[i] = slice.getAsJsonArray().get(i).getAsFloat();
        } else if (slice.isJsonPrimitive() && slice.getAsJsonPrimitive().isNumber()) java.util.Arrays.fill(sides, slice.getAsFloat());
        for (final float side : sides) if (!Float.isFinite(side) || side < 0 || side > 16384)
            throw new IllegalArgumentException("Invalid native form nine-slice");
        if (width == 0) { sides[0] = 0; sides[2] = 0; }
        if (height == 0) { sides[1] = 0; sides[3] = 0; }
        float baseWidth = BedrockFormLayout.vector(node, "base_size", 0, 0);
        float baseHeight = BedrockFormLayout.vector(node, "base_size", 1, 0);
        if (baseWidth == 0 || baseHeight == 0) { baseWidth = sourceWidth; baseHeight = sourceHeight; }
        final float[] dx = {x, x + sides[0], x + width - sides[2], x + width};
        final float[] dy = {y, y + sides[1], y + height - sides[3], y + height};
        final float[] sx = {u, u + sides[0] * sourceWidth / baseWidth, u + sourceWidth - sides[2] * sourceWidth / baseWidth, u + sourceWidth};
        final float[] sy = {v, v + sides[1] * sourceHeight / baseHeight, v + sourceHeight - sides[3] * sourceHeight / baseHeight, v + sourceHeight};
        final List<Region> result = new ArrayList<>(9);
        for (final int[] cell : ORDER) result.add(new Region(dx[cell[0]], dy[cell[1]], dx[cell[0] + 1], dy[cell[1] + 1],
            sx[cell[0]], sy[cell[1]], sx[cell[0] + 1], sy[cell[1] + 1]));
        return List.copyOf(result);
    }

    record Region(float x0, float y0, float x1, float y1, float u0, float v0, float u1, float v1) {}
}
