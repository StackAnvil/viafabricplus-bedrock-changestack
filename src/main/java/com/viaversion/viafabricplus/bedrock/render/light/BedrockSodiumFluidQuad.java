/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.render.light;

/** The block-local vertex positions of Sodium's fluid quad, which its own quad view already provides. */
public interface BedrockSodiumFluidQuad {
    float sodium$getX(int index);

    float sodium$getZ(int index);
}
