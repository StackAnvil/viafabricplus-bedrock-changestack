/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.injection.mixin.compat.sodium;

import com.viaversion.viafabricplus.bedrock.block.BedrockBlockFace;
import com.viaversion.viafabricplus.bedrock.block.BedrockSodiumQuad;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "net.caffeinemc.mods.sodium.client.render.model.MutableQuadViewImpl", remap = false)
public abstract class MixinSodiumMutableQuad {
    @Inject(method = "clear", at = @At("RETURN"))
    private void clearNativeMaterial(final CallbackInfo ci) {
        ((BedrockSodiumQuad) this).viaFabricPlusBedrock$lighting(null);
    }

    @Inject(method = "fromBakedQuad", at = @At("RETURN"))
    private void retainNativeMaterial(final BakedQuad source, final CallbackInfoReturnable<?> cir) {
        ((BedrockSodiumQuad) this).viaFabricPlusBedrock$lighting(((BedrockBlockFace) (Object) source).viaFabricPlusBedrock$lighting());
    }

    @Inject(method = "copyFrom", at = @At("RETURN"))
    private void copyNativeMaterial(@Coerce final Object source, final CallbackInfoReturnable<?> cir) {
        ((BedrockSodiumQuad) this).viaFabricPlusBedrock$lighting(((BedrockSodiumQuad) source).viaFabricPlusBedrock$lighting());
    }

}
