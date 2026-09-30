/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.render;

import com.viaversion.viafabricplus.bedrock.appearance.BedrockBoneAnimation;

import java.util.Map;

public interface BedrockEmoteRenderState {
    Map<String, BedrockBoneAnimation.Transform> bedrockEmotePose();

    void bedrockEmotePose(Map<String, BedrockBoneAnimation.Transform> pose);
}
