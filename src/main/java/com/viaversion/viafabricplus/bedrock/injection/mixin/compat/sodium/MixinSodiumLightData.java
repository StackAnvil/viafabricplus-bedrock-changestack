/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.injection.mixin.compat.sodium;

import com.viaversion.viafabricplus.bedrock.block.BedrockSodiumLightData;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;

@Pseudo
@Mixin(targets = "net.caffeinemc.mods.sodium.client.model.light.data.QuadLightData", remap = false)
public abstract class MixinSodiumLightData implements BedrockSodiumLightData {
    @Shadow @Final public float[] br;
    @Shadow @Final public int[] lm;

    @Override
    public float[] viaFabricPlusBedrock$brightness() {
        return this.br;
    }

    @Override
    public int[] viaFabricPlusBedrock$light() {
        return this.lm;
    }

}
