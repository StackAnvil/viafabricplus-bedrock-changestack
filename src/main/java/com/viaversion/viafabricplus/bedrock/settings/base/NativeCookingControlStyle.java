/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.settings.base;

import com.viaversion.viafabricplus.api.settings.base.EnumSetting;
import net.minecraft.network.chat.Component;

/** Explicit interaction preference; Java mouse events do not identify a touchscreen. */
public enum NativeCookingControlStyle implements EnumSetting.EnumValue {
    MOUSE_AND_KEYBOARD(1, "mouse"), TOUCH(2, "touch");

    private final int inputMode;
    private final String key;

    NativeCookingControlStyle(final int inputMode, final String key) {
        this.inputMode = inputMode;
        this.key = key;
    }

    public int inputMode() { return this.inputMode; }

    @Override public Component component() {
        return Component.translatable("bedrock_settings.viafabricplus.native_cooking_controls." + this.key);
    }
}
