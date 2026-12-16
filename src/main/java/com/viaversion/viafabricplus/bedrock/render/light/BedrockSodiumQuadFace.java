/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.render.light;

import net.minecraft.core.Direction;

/** Sodium's quad light face, which Sodium's quad view already provides under this name. */
public interface BedrockSodiumQuadFace {
    Direction sodium$getLightFace();
}
