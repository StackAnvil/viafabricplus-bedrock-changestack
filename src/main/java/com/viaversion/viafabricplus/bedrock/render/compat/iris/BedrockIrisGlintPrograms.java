/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.render.compat.iris;

import net.irisshaders.iris.pipeline.programs.ExtendedShader;
import net.irisshaders.iris.pipeline.programs.ShaderKey;

/** Native specializations share the active Iris pipeline's normal program lifetime. */
public interface BedrockIrisGlintPrograms {
    record Key(ShaderKey body, BedrockIrisGlint.Lighting lighting) {}

    ExtendedShader viaFabricPlusBedrock$glintProgram(ShaderKey body, BedrockIrisGlint.Lighting lighting);
}
