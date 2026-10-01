/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.injection.access;

import net.minecraft.client.sounds.ChannelAccess;

public interface IBedrockChannelAccess {
    void viaFabricPlusBedrock$release(ChannelAccess.ChannelHandle handle, Runnable cleanup);
}
