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

import com.mojang.renderpearl.util.TextureViewAndSampler;
import com.viaversion.viafabricplus.bedrock.render.compat.iris.BedrockIrisGlint;
import com.viaversion.viafabricplus.bedrock.render.compat.iris.BedrockIrisMaskedTexture;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Map;

@Pseudo
@Mixin(targets = "net.irisshaders.iris.pipeline.programs.ExtendedShader", remap = false)
public abstract class MixinIrisWorldTextures {
    @Shadow private Map<String, Object> drawResources;

    @Inject(method = "texture", at = @At("HEAD"), cancellable = true)
    private void viaFabricPlusBedrock$worldTexture(final int unit, final CallbackInfoReturnable<TextureViewAndSampler> cir) {
        final String name = switch (unit) {
            case BedrockIrisMaskedTexture.UNIT -> BedrockIrisMaskedTexture.SAMPLER;
            case BedrockIrisGlint.UNIT -> BedrockIrisGlint.SAMPLER;
            case BedrockIrisMaskedTexture.PATTERN_UNIT -> BedrockIrisMaskedTexture.PATTERN_SAMPLER;
            default -> null;
        };
        // A shared shader may also draw a vanilla surface. Let Iris supply its fallback for absent textures.
        if (name != null) cir.setReturnValue(this.drawResources.get(name) instanceof TextureViewAndSampler texture ? texture : null);
    }
}
