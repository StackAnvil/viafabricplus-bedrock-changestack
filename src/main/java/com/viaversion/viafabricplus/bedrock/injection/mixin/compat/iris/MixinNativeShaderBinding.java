/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2021-2026 the original authors
 *                         - Florian Reuth <git@florianreuth.de>
 *                         - RK_01/RaphiMC
 * Copyright (C) 2023-2026 ViaVersion and contributors
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>.
 */

package com.viaversion.viafabricplus.bedrock.injection.mixin.compat.iris;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.mojang.renderpearl.backend.opengl.GlRenderPipeline;
import com.viaversion.viafabricplus.bedrock.injection.access.IBedrockShaderPipeline;
import com.viaversion.viafabricplus.bedrock.render.BedrockShaderAlpha;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(GlRenderPipeline.class)
public abstract class MixinNativeShaderBinding implements IBedrockShaderPipeline {
    @Unique
    private float viaFabricPlusBedrock$alphaReference = Float.NaN;

    @Unique
    private boolean viaFabricPlusBedrock$masked;

    @Unique
    private boolean viaFabricPlusBedrock$playerFade;

    @Override
    public void viaFabricPlusBedrock$material(final float reference, final boolean masked, final boolean playerFade) {
        this.viaFabricPlusBedrock$alphaReference = reference;
        this.viaFabricPlusBedrock$masked = masked;
        this.viaFabricPlusBedrock$playerFade = playerFade;
    }

    @WrapMethod(method = "bind")
    private void viaFabricPlusBedrock$material(final Operation<Void> original) {
        BedrockShaderAlpha.bind(this.viaFabricPlusBedrock$alphaReference, this.viaFabricPlusBedrock$masked, this.viaFabricPlusBedrock$playerFade, () -> original.call());
    }
}
