/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.injection.mixin.compat.indigo;

import com.mojang.blaze3d.vertex.QuadInstance;
import com.viaversion.viafabricplus.bedrock.render.light.BedrockTerrainLight;
import net.fabricmc.fabric.api.client.renderer.v1.mesh.MutableQuadView;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "net.fabricmc.fabric.impl.client.indigo.renderer.render.TerrainAltModelBlockRendererImpl", remap = false)
public abstract class MixinIndigoTerrainQuadSplit {
    @Shadow @Final private QuadInstance quadInstance;

    // Indigo writes the quad and its brightness separately. Rotate both after ambient occlusion is calculated.
    @Inject(method = "transform", at = @At("RETURN"))
    private void nativeSplitFace(final MutableQuadView quad, final CallbackInfoReturnable<Boolean> cir) {
        if (!cir.getReturnValueZ() || !BedrockTerrainLight.active() || BedrockTerrainLight.quadVertex(quad.lightFace(), 0) == 0) return;
        final float x = quad.x(0), y = quad.y(0), z = quad.z(0), u = quad.u(0), v = quad.v(0);
        final int light = quad.lightmap(0), color = quad.color(0);
        final short brightness = this.quadInstance.getBrightness(0);
        for (int i = 0; i < 3; i++) {
            final int next = i + 1;
            quad.pos(i, quad.x(next), quad.y(next), quad.z(next)).uv(i, quad.u(next), quad.v(next))
                    .lightmap(i, quad.lightmap(next)).color(i, quad.color(next));
            this.quadInstance.setBrightness(i, this.quadInstance.getBrightness(next));
        }
        quad.pos(3, x, y, z).uv(3, u, v).lightmap(3, light).color(3, color);
        this.quadInstance.setBrightness(3, brightness);
    }
}
