/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.appearance;

import java.io.IOException;

/** Native recipe side flags for owned, free, and built-in arms and legs. */
public enum BedrockLimbSide {
    BOTH("", 3),
    LEFT("l", 1),
    RIGHT("r", 2);

    private final String suffix;
    private final int mask;

    BedrockLimbSide(final String suffix, final int mask) {
        this.suffix = suffix;
        this.mask = mask;
    }

    public int mask() {
        return this.mask;
    }

    public static BedrockLimbSide fromRecipe(final String id) {
        return switch (flags(id)) {
            case "l", "fl", "dl" -> LEFT;
            case "r", "fr", "dr" -> RIGHT;
            default -> BOTH;
        };
    }

    static boolean supportsSides(final String id) {
        if (id.endsWith("/")) return false;
        return switch (flags(id)) {
            case "", "l", "r", "f", "fl", "fr", "d", "dl", "dr" -> true;
            default -> false;
        };
    }

    public String recipe(final String id) throws IOException {
        if (!supportsSides(id)) throw new IOException("This limb piece has unknown recipe flags");
        final int separator = id.indexOf('/');
        final String base = separator < 0 ? id : id.substring(0, separator);
        final String flags = flags(id);
        final String source = flags.startsWith("f") ? "f" : flags.startsWith("d") ? "d" : "";
        final String suffix = source + this.suffix;
        return suffix.isEmpty() ? base : base + "/" + suffix;
    }

    private static String flags(final String id) {
        final int separator = id.indexOf('/');
        return separator < 0 ? "" : id.substring(separator + 1);
    }

    public String packetType(final String category) {
        final String limb = "persona_arms".equals(category) ? "Arm" : "Leg";
        return this == BOTH ? limb + "s" : (this == LEFT ? "Left" : "Right") + limb;
    }

    static BedrockLimbSide fromMask(final int mask) {
        return mask == 1 ? LEFT : mask == 2 ? RIGHT : BOTH;
    }
}
