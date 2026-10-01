/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.injection.mixin.features.render;

import com.viaversion.viafabricplus.bedrock.appearance.BedrockBoneAnimation;
import com.viaversion.viafabricplus.bedrock.render.BedrockPlayerAnimationState;

import net.minecraft.client.renderer.entity.state.AvatarRenderState;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

import java.util.Map;

@Mixin(AvatarRenderState.class)
public abstract class MixinAvatarAnimationState implements BedrockPlayerAnimationState {
    @Unique private Map<String, BedrockBoneAnimation.Transform> bedrock$animationPose = Map.of();

    @Override
    public Map<String, BedrockBoneAnimation.Transform> bedrockAnimationPose() {
        return this.bedrock$animationPose;
    }

    @Override
    public void bedrockAnimationPose(final Map<String, BedrockBoneAnimation.Transform> pose) {
        this.bedrock$animationPose = pose;
    }
}
