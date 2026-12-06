/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.injection.mixin.compat.indigo;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.viaversion.viafabricplus.bedrock.render.light.BedrockTerrainLight;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Fabric API's Indigo renderer meshes terrain with its own smooth light blend instead of {@code BlockModelLighter}, so
 * it needs the same native vertex rule.
 */
@Pseudo
@Mixin(targets = "net.fabricmc.fabric.impl.client.indigo.renderer.aocalc.AoCalculator", remap = false)
public abstract class MixinIndigoTerrainVertexLight {
    @WrapOperation(method = "computeFace(Lnet/fabricmc/fabric/impl/client/indigo/renderer/aocalc/AoFaceData;Lnet/minecraft/core/Direction;ZLnet/minecraft/core/Direction;)V",
            at = @At(value = "INVOKE", target = "Lnet/fabricmc/fabric/impl/client/indigo/renderer/aocalc/AoCalculator;meanLight(IIIIZZZZ)I"))
    private int nativeVertexLight(final int first, final int second, final int third, final int fourth, final boolean firstFlag,
                                  final boolean secondFlag, final boolean thirdFlag, final boolean fourthFlag, final Operation<Integer> original) {
        if (!BedrockTerrainLight.active()) return original.call(first, second, third, fourth, firstFlag, secondFlag, thirdFlag, fourthFlag);
        return BedrockTerrainLight.vertexLight(first, second, third, fourth);
    }
}
