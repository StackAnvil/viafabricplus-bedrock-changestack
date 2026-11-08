/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.render.compat.iris;

import java.util.Map;

/** Native image aliases retain their external units independently of shader-pack sampler overrides. */
public final class BedrockIrisSamplers {
    public static final Map<String, Integer> EXTERNAL = Map.of(
            BedrockIrisMaskedTexture.SAMPLER, BedrockIrisMaskedTexture.UNIT,
            BedrockIrisGlint.SAMPLER, BedrockIrisGlint.UNIT,
            BedrockIrisMaskedTexture.PATTERN_SAMPLER, BedrockIrisMaskedTexture.PATTERN_UNIT,
            BedrockIrisGlint.LIGHTMAP, BedrockIrisGlint.LIGHTMAP_UNIT);

    private BedrockIrisSamplers() {}
}
