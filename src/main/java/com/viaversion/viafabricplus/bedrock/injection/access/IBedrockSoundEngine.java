/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.injection.access;

import net.minecraft.client.sounds.ChannelAccess;
import net.minecraft.sounds.SoundSource;

public interface IBedrockSoundEngine {
    boolean viaFabricPlusBedrock$isLoaded();
    ChannelAccess viaFabricPlusBedrock$channels();
    float viaFabricPlusBedrock$categoryGain(float volume, SoundSource source);
}
