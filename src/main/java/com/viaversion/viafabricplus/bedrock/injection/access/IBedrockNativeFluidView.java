/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.injection.access;

import net.minecraft.world.level.material.FluidState;
import org.jetbrains.annotations.Nullable;

/** Position-aware native fluid input for chunk render views. Null preserves the Java fallback. */
public interface IBedrockNativeFluidView {
    @Nullable FluidState viaFabricPlusBedrock$fluidState(int x, int y, int z);
}
