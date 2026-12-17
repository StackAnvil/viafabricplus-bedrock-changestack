/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.render.compat.iris;

import net.irisshaders.iris.pipeline.programs.ExtendedShader;
import net.irisshaders.iris.pipeline.programs.ShaderKey;

/** Programs belong to the current Iris pipeline and expire with its normal shader lifetime. */
public interface BedrockIrisEmission {
    record Key(ShaderKey body, ShaderKey emission) {}

    ExtendedShader viaFabricPlusBedrock$emissionProgram(ShaderKey body, ShaderKey emission);
}
