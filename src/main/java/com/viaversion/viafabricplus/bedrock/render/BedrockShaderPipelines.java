/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.render;

import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Map;

/** Shader-pack equivalents for native pipelines, independent of an installed shader mod. */
public final class BedrockShaderPipelines {
    private static final Map<RenderPipeline, RenderPipeline> EQUIVALENTS = Collections.synchronizedMap(new IdentityHashMap<>());

    private BedrockShaderPipelines() {
    }

    public static RenderPipeline register(final RenderPipeline nativePipeline, final RenderPipeline shaderPipeline) {
        EQUIVALENTS.put(nativePipeline, shaderPipeline);
        return nativePipeline;
    }

    public static RenderPipeline equivalent(final RenderPipeline pipeline) {
        return EQUIVALENTS.getOrDefault(pipeline, pipeline);
    }
}
