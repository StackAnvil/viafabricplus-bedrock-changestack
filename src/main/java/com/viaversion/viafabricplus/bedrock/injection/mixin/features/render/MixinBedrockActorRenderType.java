/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.injection.mixin.features.render;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.buffers.GpuBufferSlice;
import com.viaversion.viafabricplus.bedrock.injection.access.IBedrockActorDynamicData;
import com.viaversion.viafabricplus.bedrock.injection.access.IBedrockActorPreparedRenderType;
import com.viaversion.viafabricplus.bedrock.injection.access.IBedrockActorRenderType;
import com.viaversion.viafabricplus.bedrock.render.BedrockActorGlint;
import com.viaversion.viafabricplus.bedrock.render.BedrockActorTint;
import com.viaversion.viafabricplus.bedrock.render.BedrockActorPattern;
import com.viaversion.viafabricplus.bedrock.render.BedrockActorUvTransform;
import net.minecraft.client.renderer.DynamicGpuData;
import net.minecraft.client.renderer.rendertype.PreparedRenderType;
import net.minecraft.client.renderer.rendertype.RenderType;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(RenderType.class)
public abstract class MixinBedrockActorRenderType implements IBedrockActorRenderType {
    @Unique
    private float bedrock$multiplier = 1F;

    @Unique
    private BedrockActorUvTransform bedrock$uv = BedrockActorUvTransform.IDENTITY;

    @Unique
    private BedrockActorGlint bedrock$glint;

    @Unique
    private BedrockActorTint bedrock$tint;

    @Unique
    private BedrockActorPattern bedrock$pattern;

    @Override
    public void bedrock$pattern(final BedrockActorPattern pattern) { this.bedrock$pattern = pattern; }

    @Override
    public void bedrock$tint(final BedrockActorTint tint) { this.bedrock$tint = tint; }

    @Override
    public void bedrock$glint(final BedrockActorGlint glint) {
        this.bedrock$glint = glint;
    }

    @Inject(method = "prepare", at = @At("RETURN"))
    private void bedrock$prepareMaterialUniforms(final CallbackInfoReturnable<PreparedRenderType> cir) {
        if (this.bedrock$pattern != null) {
            final var slice = ((IBedrockActorDynamicData) RenderSystem.getDynamicUniforms()).bedrock$writePattern(this.bedrock$pattern);
            ((IBedrockActorPreparedRenderType) (Object) cir.getReturnValue()).bedrock$pattern(slice, this.bedrock$pattern);
        }
        if (this.bedrock$tint != null) {
            final var slice = ((IBedrockActorDynamicData) RenderSystem.getDynamicUniforms()).bedrock$writeTint(this.bedrock$tint);
            ((IBedrockActorPreparedRenderType) (Object) cir.getReturnValue()).bedrock$tint(slice, this.bedrock$tint);
        }
        if (this.bedrock$glint != null) {
            final var slice = ((IBedrockActorDynamicData) RenderSystem.getDynamicUniforms()).bedrock$writeGlint(this.bedrock$glint);
            ((IBedrockActorPreparedRenderType) (Object) cir.getReturnValue()).bedrock$glint(slice);
        }
    }

    @Override
    public void bedrock$uvTransform(final BedrockActorUvTransform transform) {
        this.bedrock$uv = transform;
    }

    @Override
    public void bedrock$lightColorMultiplier(final float multiplier) {
        this.bedrock$multiplier = multiplier;
    }

    @WrapOperation(method = "writeDynamicTransforms", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/DynamicGpuData;writeTransform(Lorg/joml/Matrix4f;Lorg/joml/Matrix4f;)Lcom/mojang/renderpearl/api/buffers/GpuBufferSlice;"))
    private GpuBufferSlice actorMultiplier(final DynamicGpuData data, final Matrix4f modelView, final Matrix4f texture, final Operation<GpuBufferSlice> original) {
        if (this.bedrock$multiplier == 1F && this.bedrock$uv.equals(BedrockActorUvTransform.IDENTITY)) {
            return original.call(data, modelView, texture);
        }
        return data.writeTransform(modelView, new Vector4f(this.bedrock$multiplier, this.bedrock$multiplier, this.bedrock$multiplier, 1F), new Vector3f(), this.bedrock$uv.apply(texture));
    }
}
