/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.screen.form;

/** Applies the native label size multiplier to the selected font's metrics and drawing. */
final class BedrockFormFont {
    private BedrockFormFont() {}

    static float scale(final BedrockFormScene.Node node) {
        final float multiplier = switch (node.string("font_size", "normal")) {
            case "small" -> .5F;
            case "large" -> 2F;
            case "extra_large" -> 4F;
            default -> 1F;
        };
        final float scale = multiplier * node.number("font_scale_factor", 1);
        if (!Float.isFinite(scale) || scale < 0) throw new IllegalArgumentException("Unsupported native form font scale");
        return scale;
    }

    static int wrapWidth(final BedrockFormScene.Node node, final float width) {
        final float scale = scale(node);
        return scale == 0 ? Integer.MAX_VALUE : Math.max(1, (int) (width / scale));
    }

    static BedrockFormLayout.Size intrinsic(final BedrockFormScene.Node node, final float width,
                                             final int lines, final int lineHeight) {
        final float scale = scale(node);
        return new BedrockFormLayout.Size(width * scale, lines * lineHeight * scale);
    }

    static BedrockFormLayout.Size constrained(final BedrockFormScene.Node node, final float width,
                                               final int lines, final int lineHeight) {
        return new BedrockFormLayout.Size(width, lines * lineHeight * scale(node));
    }
}
