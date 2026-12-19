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

package com.viaversion.viafabricplus.bedrock.injection.mixin.features.render;

import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.vertex.SectionBufferBuilder;
import com.viaversion.viafabricplus.bedrock.render.light.BedrockWaterSurface;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(SectionBufferBuilder.class)
public abstract class MixinWaterSectionBuffer {
    @ModifyArg(method = "addFluidQuad", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vertex/SectionBufferBuilder;addQuad(Lnet/minecraft/client/resources/model/geometry/BakedQuad;FFFIIJ)V"), index = 6)
    private long waterLight(final long light, @Local(argsOnly = true) final BakedQuad quad) {
        return BedrockWaterSurface.sectionLight(quad, light);
    }
}
