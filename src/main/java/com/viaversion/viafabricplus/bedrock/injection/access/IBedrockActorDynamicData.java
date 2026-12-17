/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.injection.access;

import com.mojang.renderpearl.api.buffers.GpuBufferSlice;
import com.viaversion.viafabricplus.bedrock.render.BedrockActorGlint;
import com.viaversion.viafabricplus.bedrock.render.BedrockActorTint;
import com.viaversion.viafabricplus.bedrock.render.BedrockActorPattern;

public interface IBedrockActorDynamicData {
    GpuBufferSlice viaFabricPlusBedrock$writeGlint(BedrockActorGlint glint);

    GpuBufferSlice viaFabricPlusBedrock$writeTint(BedrockActorTint tint);

    GpuBufferSlice viaFabricPlusBedrock$writePattern(BedrockActorPattern pattern);
}
