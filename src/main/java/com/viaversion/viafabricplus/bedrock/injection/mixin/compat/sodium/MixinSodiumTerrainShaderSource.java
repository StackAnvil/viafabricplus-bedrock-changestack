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

package com.viaversion.viafabricplus.bedrock.injection.mixin.compat.sodium;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.mojang.renderpearl.api.pipeline.ShaderType;
import com.viaversion.viafabricplus.bedrock.render.light.BedrockTerrainPipelines;
import net.minecraft.client.renderer.ShaderManager;
import net.minecraft.resources.Identifier;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

/** Builds the per-fragment terrain shaders from the loaded Java and Sodium sources. */
@Mixin(ShaderManager.Configs.class)
public abstract class MixinSodiumTerrainShaderSource {
    @Shadow public abstract @Nullable String getShader(Identifier id, ShaderType type);

    @ModifyReturnValue(method = "getShader", at = @At("RETURN"))
    private @Nullable String nativePixelLight(final @Nullable String source, final Identifier id, final ShaderType type) {
        if (source != null) return source;
        if (type == ShaderType.VERTEX && BedrockTerrainPipelines.PIXEL_LIGHT.equals(id)) {
            final String terrain = this.getShader(BedrockTerrainPipelines.TERRAIN, type);
            return terrain == null ? null : BedrockTerrainPipelines.terrainVertexSource(terrain);
        }
        if (!BedrockTerrainPipelines.SODIUM_PIXEL_LIGHT.equals(id)) return null;
        final String sodium = this.getShader(BedrockTerrainPipelines.SODIUM, type);
        return sodium == null ? null : BedrockTerrainPipelines.sodiumSource(sodium, type);
    }
}
