/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.injection.mixin.compat.sodium;

import com.viaversion.viafabricplus.bedrock.block.BedrockSodiumQuad;
import net.raphimc.viabedrock.api.model.CustomBlockLighting;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "net.caffeinemc.mods.sodium.client.render.model.QuadViewImpl", remap = false)
public abstract class MixinSodiumQuad implements BedrockSodiumQuad {
    @Unique private CustomBlockLighting viaFabricPlusBedrock$lighting;

    @Inject(method = "load", at = @At("RETURN"))
    private void clearLoadedNativeMaterial(final CallbackInfo ci) {
        this.viaFabricPlusBedrock$lighting = null;
    }

    @Override
    public CustomBlockLighting viaFabricPlusBedrock$lighting() {
        return this.viaFabricPlusBedrock$lighting;
    }

    @Override
    public void viaFabricPlusBedrock$lighting(final CustomBlockLighting lighting) {
        this.viaFabricPlusBedrock$lighting = lighting;
    }

}
