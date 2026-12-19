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

import net.minecraft.client.renderer.RenderPassLayouts;
import com.mojang.blaze3d.pipeline.PipelineCache;
import java.util.stream.Stream;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.viaversion.viafabricplus.bedrock.render.BedrockActorRenderTypes;
import com.viaversion.viafabricplus.bedrock.render.BedrockShaderEmission;
import java.util.ArrayList;
import net.minecraft.client.renderer.pipeline.RenderPipelines;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(RenderPipelines.class)
public abstract class MixinBedrockActorPipelines {
    @ModifyReturnValue(method = "staticPipelinesToPrecompile", at = @At("RETURN"))
    private static Stream<PipelineCache.Key> includeActorPipelines(final Stream<PipelineCache.Key> pipelines) {
        final var result = new ArrayList<RenderPipeline>();
        result.addAll(BedrockActorRenderTypes.PIPELINES);
        result.addAll(BedrockShaderEmission.PIPELINES);
        return Stream.concat(pipelines, result.stream().map(pipeline ->
                new PipelineCache.Key(pipeline, RenderPassLayouts.COLOR_DEPTH.subpass(0))));
    }
}
