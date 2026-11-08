/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.injection.access;

import com.mojang.renderpearl.api.buffers.GpuBufferSlice;
import com.viaversion.viafabricplus.bedrock.render.BedrockActorTint;
import com.viaversion.viafabricplus.bedrock.render.BedrockActorPattern;

public interface IBedrockActorPreparedRenderType {
    void bedrock$glint(GpuBufferSlice slice);

    void bedrock$tint(GpuBufferSlice slice, BedrockActorTint tint);

    void bedrock$pattern(GpuBufferSlice slice, BedrockActorPattern pattern);
}
