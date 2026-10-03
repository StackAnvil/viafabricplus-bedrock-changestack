/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.settings;

import com.viaversion.viafabricplus.api.settings.base.EnumSetting;
import net.minecraft.network.chat.Component;

public enum StoreSignInMode implements EnumSetting.EnumValue {
    ASK,
    ALLOW,
    NEVER;

    @Override
    public Component component() {
        return Component.translatable("bedrock_settings.viafabricplus.store_sign_in." + name().toLowerCase(java.util.Locale.ROOT));
    }
}
