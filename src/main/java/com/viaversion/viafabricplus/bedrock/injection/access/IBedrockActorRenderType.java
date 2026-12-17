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
    void viaFabricPlusBedrock$lightColorMultiplier(float multiplier);

    void viaFabricPlusBedrock$uvTransform(BedrockActorUvTransform transform);

    void viaFabricPlusBedrock$glint(BedrockActorGlint glint);

    void viaFabricPlusBedrock$tint(BedrockActorTint tint);

    void viaFabricPlusBedrock$pattern(BedrockActorPattern pattern);
}
