/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.settings.base;

import com.viaversion.viafabricplus.api.settings.base.EnumSetting;
import net.minecraft.network.chat.Component;

/** Desktop GuiData offsets; each viewport clamps the preference to its supported range. */
public enum NativeUiScale implements EnumSetting.EnumValue {
    DEFAULT(0), SMALLER(-1), SMALLER_TWO(-2), SMALLER_THREE(-3), SMALLEST(-4);

    private final int offset;

    NativeUiScale(final int offset) { this.offset = offset; }

    public int offset() { return this.offset; }

    @Override
    public Component component() {
        return this == DEFAULT
                ? Component.translatable("bedrock_settings.viafabricplus.native_ui_scale.default")
                : Component.literal(Integer.toString(this.offset));
    }
}
