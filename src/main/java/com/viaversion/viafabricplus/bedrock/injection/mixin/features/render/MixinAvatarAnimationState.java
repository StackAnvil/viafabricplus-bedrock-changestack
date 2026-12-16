/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.injection.mixin.features.render;

import com.viaversion.viafabricplus.bedrock.appearance.BedrockBoneAnimation;
import com.viaversion.viafabricplus.bedrock.appearance.BedrockActorAnimation;
import com.viaversion.viafabricplus.bedrock.render.BedrockPlayerAnimationState;
import com.viaversion.viafabricplus.bedrock.render.BedrockPlayerAttachables;
import java.util.List;

import net.minecraft.client.renderer.entity.state.AvatarRenderState;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

import java.util.Map;

@Mixin(AvatarRenderState.class)
public abstract class MixinAvatarAnimationState implements BedrockPlayerAnimationState, BedrockPlayerAttachables.State {
    @Unique private boolean bedrock$armorHidden;

    @Override
    public boolean bedrockArmorHidden() { return this.bedrock$armorHidden; }

    @Override
    public void bedrockArmorHidden(final boolean hidden) { this.bedrock$armorHidden = hidden; }


    @Unique private BedrockActorAnimation.Visibility bedrock$bodyVisibility = BedrockActorAnimation.Visibility.UNSPECIFIED;

    @Override
    public BedrockActorAnimation.Visibility bedrockBodyVisibility() { return this.bedrock$bodyVisibility; }

    @Override
    public void bedrockBodyVisibility(final BedrockActorAnimation.Visibility visibility) { this.bedrock$bodyVisibility = visibility; }

    @Unique private List<BedrockPlayerAttachables.Surface> bedrock$attachables = List.of();

    @Override
    public List<BedrockPlayerAttachables.Surface> bedrockAttachables() { return this.bedrock$attachables; }

    @Override
    public void bedrockAttachables(final List<BedrockPlayerAttachables.Surface> surfaces) { this.bedrock$attachables = surfaces; }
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
