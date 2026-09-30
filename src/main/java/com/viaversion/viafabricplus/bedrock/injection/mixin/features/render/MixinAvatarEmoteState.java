/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.injection.mixin.features.render;

import com.viaversion.viafabricplus.bedrock.appearance.BedrockBoneAnimation;
import com.viaversion.viafabricplus.bedrock.render.BedrockEmoteRenderState;

import net.minecraft.client.renderer.entity.state.AvatarRenderState;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

import java.util.Map;

@Mixin(AvatarRenderState.class)
public abstract class MixinAvatarEmoteState implements BedrockEmoteRenderState {
    @Unique private Map<String, BedrockBoneAnimation.Transform> bedrock$emotePose = Map.of();

    @Override
    public Map<String, BedrockBoneAnimation.Transform> bedrockEmotePose() {
        return this.bedrock$emotePose;
    }

    @Override
    public void bedrockEmotePose(final Map<String, BedrockBoneAnimation.Transform> pose) {
        this.bedrock$emotePose = pose;
    }
}
