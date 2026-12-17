/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.injection.mixin.compat.sodium;

import com.viaversion.viafabricplus.bedrock.render.light.BedrockSodiumQuadFace;
import com.viaversion.viafabricplus.bedrock.render.light.BedrockTerrainLight;
import net.minecraft.core.Direction;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Emits Sodium's terrain quads in the native triangle split. */
@Pseudo
@Mixin(targets = "net.caffeinemc.mods.sodium.client.render.chunk.compile.pipeline.BlockRenderer", remap = false)
public abstract class MixinSodiumTerrainQuadSplit {
    @Unique
    private Direction viaFabricPlusBedrock$splitFace;

    @Inject(method = "bufferQuad", at = @At("HEAD"))
    private void nativeSplitFace(@Coerce final Object quad, final float[] brightness, @Coerce final Object material, final CallbackInfo ci) {
        viaFabricPlusBedrock$splitFace = BedrockTerrainLight.active() ? ((BedrockSodiumQuadFace) quad).sodium$getLightFace() : null;
    }

    @ModifyArg(method = "bufferQuad", at = @At(value = "INVOKE",
            target = "Lnet/caffeinemc/mods/sodium/client/model/quad/properties/ModelQuadOrientation;getVertexIndex(I)I"))
    private int nativeVertex(final int vertex) {
        return viaFabricPlusBedrock$splitFace == null ? vertex : BedrockTerrainLight.quadVertex(viaFabricPlusBedrock$splitFace, vertex);
    }
}
