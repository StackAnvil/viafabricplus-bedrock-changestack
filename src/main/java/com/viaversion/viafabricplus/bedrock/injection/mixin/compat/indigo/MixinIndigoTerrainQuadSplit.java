/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.injection.mixin.compat.indigo;

import com.mojang.blaze3d.vertex.VertexConsumer;
import com.viaversion.viafabricplus.bedrock.render.light.BedrockTerrainLight;
import net.minecraft.core.Direction;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Emits Indigo's terrain quads in the native triangle split by reading each emitted vertex from its rotated index. */
@Pseudo
@Mixin(targets = "net.fabricmc.fabric.impl.client.indigo.renderer.mesh.QuadViewImpl", remap = false)
public abstract class MixinIndigoTerrainQuadSplit {
    @Unique
    private static final String BUFFER = "buffer(ILcom/mojang/blaze3d/vertex/VertexConsumer;)V";
    @Unique
    private Direction bedrock$splitFace;

    @Shadow
    public abstract Direction lightFace();

    @Inject(method = BUFFER, at = @At("HEAD"))
    private void nativeSplitFace(final int flags, final VertexConsumer consumer, final CallbackInfo ci) {
        bedrock$splitFace = BedrockTerrainLight.active() ? this.lightFace() : null;
    }

    @ModifyArg(method = BUFFER, at = @At(value = "INVOKE", target = "Lnet/fabricmc/fabric/impl/client/indigo/renderer/mesh/QuadViewImpl;x(I)F"), index = 0)
    private int nativeXVertex(final int vertex) {
        return bedrock$vertex(vertex);
    }

    @ModifyArg(method = BUFFER, at = @At(value = "INVOKE", target = "Lnet/fabricmc/fabric/impl/client/indigo/renderer/mesh/QuadViewImpl;y(I)F"), index = 0)
    private int nativeYVertex(final int vertex) {
        return bedrock$vertex(vertex);
    }

    @ModifyArg(method = BUFFER, at = @At(value = "INVOKE", target = "Lnet/fabricmc/fabric/impl/client/indigo/renderer/mesh/QuadViewImpl;z(I)F"), index = 0)
    private int nativeZVertex(final int vertex) {
        return bedrock$vertex(vertex);
    }

    @ModifyArg(method = BUFFER, at = @At(value = "INVOKE", target = "Lnet/fabricmc/fabric/impl/client/indigo/renderer/mesh/QuadViewImpl;color(I)I"), index = 0)
    private int nativeColorVertex(final int vertex) {
        return bedrock$vertex(vertex);
    }

    @ModifyArg(method = BUFFER, at = @At(value = "INVOKE", target = "Lnet/fabricmc/fabric/impl/client/indigo/renderer/mesh/QuadViewImpl;u(I)F"), index = 0)
    private int nativeUVertex(final int vertex) {
        return bedrock$vertex(vertex);
    }

    @ModifyArg(method = BUFFER, at = @At(value = "INVOKE", target = "Lnet/fabricmc/fabric/impl/client/indigo/renderer/mesh/QuadViewImpl;v(I)F"), index = 0)
    private int nativeVVertex(final int vertex) {
        return bedrock$vertex(vertex);
    }

    @ModifyArg(method = BUFFER, at = @At(value = "INVOKE", target = "Lnet/fabricmc/fabric/impl/client/indigo/renderer/mesh/QuadViewImpl;lightmap(I)I"), index = 0)
    private int nativeLightVertex(final int vertex) {
        return bedrock$vertex(vertex);
    }

    @ModifyArg(method = BUFFER, at = @At(value = "INVOKE", target = "Lnet/fabricmc/fabric/impl/client/indigo/renderer/mesh/QuadViewImpl;hasNormal(I)Z"), index = 0)
    private int nativeHasNormalVertex(final int vertex) {
        return bedrock$vertex(vertex);
    }

    @ModifyArg(method = BUFFER, at = @At(value = "INVOKE", target = "Lnet/fabricmc/fabric/impl/client/indigo/renderer/mesh/QuadViewImpl;copyNormal(ILorg/joml/Vector3f;)Lorg/joml/Vector3f;"), index = 0)
    private int nativeNormalVertex(final int vertex) {
        return bedrock$vertex(vertex);
    }

    @Unique
    private int bedrock$vertex(final int vertex) {
        return bedrock$splitFace == null ? vertex : BedrockTerrainLight.quadVertex(bedrock$splitFace, vertex);
    }
}
