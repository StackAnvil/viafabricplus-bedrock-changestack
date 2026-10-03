/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.block;

import net.raphimc.viabedrock.api.model.CustomBlockCulling;

import java.util.List;

/** Culling rules attached to authored cuboid faces and their baked terrain quads. */
public interface BedrockCullingRules {
    List<CustomBlockCulling.Rule> viaFabricPlusBedrock$cullingRules();

    void viaFabricPlusBedrock$cullingRules(List<CustomBlockCulling.Rule> rules);
}
