/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.render;

import com.viaversion.viafabricplus.bedrock.appearance.BedrockActorAnimation;
import com.viaversion.viafabricplus.bedrock.appearance.BedrockBoneAnimation;
import java.util.Map;

/** Immutable sampled geometry inputs shared by world and GUI submissions. */
public interface BedrockAnimatedEntityState {
    Map<String, BedrockBoneAnimation.Transform> pose();
    BedrockActorAnimation.Visibility visibility();
}
