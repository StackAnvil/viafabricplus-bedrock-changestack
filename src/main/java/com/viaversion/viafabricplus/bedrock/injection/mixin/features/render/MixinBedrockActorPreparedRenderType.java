/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.injection.mixin.features.render;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.mojang.renderpearl.api.buffers.GpuBufferSlice;
import com.mojang.renderpearl.api.commands.RenderPass;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import com.viaversion.viafabricplus.bedrock.injection.access.IBedrockActorPreparedRenderType;
import com.viaversion.viafabricplus.bedrock.render.BedrockActorTint;
import com.viaversion.viafabricplus.bedrock.render.BedrockActorPattern;
import com.viaversion.viafabricplus.bedrock.render.BedrockShaderTint;
import com.viaversion.viafabricplus.bedrock.render.BedrockShaderPattern;
import net.minecraft.client.renderer.StagedVertexBuffer;
import net.minecraft.client.renderer.rendertype.PreparedRenderType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PreparedRenderType.class)
public abstract class MixinBedrockActorPreparedRenderType implements IBedrockActorPreparedRenderType {
    @Unique
    private GpuBufferSlice bedrock$glint;

    @Unique
    private GpuBufferSlice bedrock$tint;

    @Unique
    private BedrockActorTint bedrock$sampledTint;

    @Unique
    private GpuBufferSlice bedrock$pattern;

    @Unique
    private BedrockActorPattern bedrock$sampledPattern;

    @Override
    public void bedrock$pattern(final GpuBufferSlice slice, final BedrockActorPattern pattern) {
        this.bedrock$pattern = slice;
        this.bedrock$sampledPattern = pattern;
    }

    @Override
    public void bedrock$tint(final GpuBufferSlice slice, final BedrockActorTint tint) {
        this.bedrock$tint = slice;
        this.bedrock$sampledTint = tint;
    }

    @WrapMethod(method = "draw")
    private void bedrock$scopeTint(final StagedVertexBuffer.ExecuteInfo info, final RenderPass pass,
                                  final RenderPipeline pipeline, final Operation<Void> original) {
        BedrockShaderPattern.bind(this.bedrock$sampledPattern,
                () -> BedrockShaderTint.bind(this.bedrock$sampledTint, () -> original.call(info, pass, pipeline)));
    }

    @Override
    public void bedrock$glint(final GpuBufferSlice slice) {
        this.bedrock$glint = slice;
    }

    @Inject(method = "draw", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/systems/RenderSystem;bindDefaultUniforms(Lcom/mojang/renderpearl/api/commands/RenderPass;)V", shift = At.Shift.AFTER))
    private void bedrock$bindMaterialUniforms(final StagedVertexBuffer.ExecuteInfo info, final RenderPass pass,
                                  final RenderPipeline pipeline, final CallbackInfo ci) {
        if (this.bedrock$glint != null) pass.setUniform("BedrockGlintInfo", this.bedrock$glint);
        if (this.bedrock$tint != null) pass.setUniform("BedrockTintInfo", this.bedrock$tint);
        if (this.bedrock$pattern != null) pass.setUniform("BedrockPatternInfo", this.bedrock$pattern);
    }
}
