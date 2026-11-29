/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.appearance;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Pattern;

/** Compiles visibility rules once, with a separate match for normalized humanoid bone names. */
public final class BedrockBonePattern {
    private final Pattern exact;
    private final Pattern humanoid;
    // Models have a fixed set of bone names, and visibility is checked for every bone on every frame.
    private final Map<String, Boolean> exactMatches = new ConcurrentHashMap<>();
    private final Map<String, Boolean> humanoidMatches = new ConcurrentHashMap<>();

    public BedrockBonePattern(final Pattern exact) {
        this.exact = exact;
        this.humanoid = Pattern.compile(exact.pattern(), exact.flags() | Pattern.CASE_INSENSITIVE);
    }

    public static BedrockBonePattern wildcard(final String pattern) {
        return new BedrockBonePattern(Pattern.compile(Pattern.quote(pattern).replace("*", "\\E.*\\Q")));
    }

    public Pattern exact() {
        return this.exact;
    }

    public boolean matches(final String bone, final boolean humanoidNames) {
        final Map<String, Boolean> matches = humanoidNames ? this.humanoidMatches : this.exactMatches;
        final Boolean cached = matches.get(bone);
        if (cached != null) return cached;
        final boolean matched = (humanoidNames ? this.humanoid : this.exact).matcher(bone).matches();
        matches.put(bone, matched);
        return matched;
    }
}
