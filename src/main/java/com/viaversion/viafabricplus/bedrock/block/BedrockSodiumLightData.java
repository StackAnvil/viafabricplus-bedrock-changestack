/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.block;

/** Sodium's four output corners, before its existing emissive and buffer processing. */
public interface BedrockSodiumLightData {
    float[] viaFabricPlusBedrock$brightness();
    int[] viaFabricPlusBedrock$light();

}
