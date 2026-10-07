/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.block;

import net.raphimc.viabedrock.api.model.CustomBlockLighting;

/** Native material retained by Sodium's reusable quad representation. */
public interface BedrockSodiumQuad {
    CustomBlockLighting viaFabricPlusBedrock$lighting();

    void viaFabricPlusBedrock$lighting(CustomBlockLighting lighting);

    float posByIndex(int vertex, int axis);

}
