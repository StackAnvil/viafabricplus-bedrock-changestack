/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.injection.mixin.features.render;

import com.viaversion.viafabricplus.bedrock.injection.access.IBedrockLightmapWeather;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

@Mixin(ClientLevel.class)
public abstract class MixinBedrockLightmapWeather extends Level implements IBedrockLightmapWeather {
    @Shadow private int skyFlashTime;

    private MixinBedrockLightmapWeather() {
        super(null, null, null, null, false, false, 0L, 0);
    }

    @Override
    public float viaFabricPlusBedrock$thunder() {
        return this.thunderLevel;
    }

    @Override
    public int viaFabricPlusBedrock$skyFlash() {
        return this.skyFlashTime;
    }
}
