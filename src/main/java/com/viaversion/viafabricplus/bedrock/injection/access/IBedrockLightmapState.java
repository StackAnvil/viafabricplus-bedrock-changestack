/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.injection.access;

import com.viaversion.viafabricplus.bedrock.render.light.BedrockLightmapParameters;
import org.jetbrains.annotations.Nullable;

public interface IBedrockLightmapState {
    @Nullable BedrockLightmapParameters viaFabricPlusBedrock$lightmap();
    void viaFabricPlusBedrock$lightmap(@Nullable BedrockLightmapParameters parameters);
}
