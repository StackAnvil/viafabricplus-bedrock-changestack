/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.injection.access;

import com.viaversion.viafabricplus.bedrock.render.BedrockActorGlint;
import com.viaversion.viafabricplus.bedrock.render.BedrockActorTint;
import com.viaversion.viafabricplus.bedrock.render.BedrockActorPattern;
import com.viaversion.viafabricplus.bedrock.render.BedrockActorUvTransform;

public interface IBedrockActorRenderType {
    void bedrock$lightColorMultiplier(float multiplier);

    void bedrock$uvTransform(BedrockActorUvTransform transform);

    void bedrock$glint(BedrockActorGlint glint);

    void bedrock$tint(BedrockActorTint tint);

    void bedrock$pattern(BedrockActorPattern pattern);
}
