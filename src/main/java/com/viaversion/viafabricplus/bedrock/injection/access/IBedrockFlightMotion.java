/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.injection.access;

import net.minecraft.world.phys.Vec3;

public interface IBedrockFlightMotion {
    void viaFabricPlusBedrock$prepareFlightInput(float inputX, float inputZ);

    void viaFabricPlusBedrock$captureFlightMotion(Vec3 motion, float friction);
}
