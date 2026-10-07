/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.block;

import net.raphimc.viabedrock.api.model.CustomBlockCulling;
import net.raphimc.viabedrock.api.model.CustomBlockLighting;

import java.util.List;

/** Native material and culling annotations retained independently of interned geometry. */
public interface BedrockBlockFace {
    List<CustomBlockCulling.Rule> viaFabricPlusBedrock$cullingRules();

    void viaFabricPlusBedrock$cullingRules(List<CustomBlockCulling.Rule> rules);
    CustomBlockLighting viaFabricPlusBedrock$lighting();

    void viaFabricPlusBedrock$lighting(CustomBlockLighting lighting);
}

