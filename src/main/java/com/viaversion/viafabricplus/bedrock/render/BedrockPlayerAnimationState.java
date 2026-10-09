/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.render;

import com.viaversion.viafabricplus.bedrock.appearance.BedrockBoneAnimation;
import com.viaversion.viafabricplus.bedrock.appearance.BedrockActorAnimation;

import java.util.Map;

public interface BedrockPlayerAnimationState {
    BedrockActorAnimation.Visibility bedrockBodyVisibility();

    void bedrockBodyVisibility(BedrockActorAnimation.Visibility visibility);

    Map<String, BedrockBoneAnimation.Transform> bedrockAnimationPose();

    void bedrockAnimationPose(Map<String, BedrockBoneAnimation.Transform> pose);
}
