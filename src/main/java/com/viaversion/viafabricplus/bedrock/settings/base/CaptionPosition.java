/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.settings.base;

import com.viaversion.viafabricplus.api.settings.base.EnumSetting;
import java.util.Locale;
import net.minecraft.network.chat.Component;

public enum CaptionPosition implements EnumSetting.EnumValue {
    TOP_RIGHT, BOTTOM_RIGHT;

    @Override
    public Component component() {
        return Component.translatable("bedrock_settings.viafabricplus.caption_position." + name().toLowerCase(Locale.ROOT));
    }
}
