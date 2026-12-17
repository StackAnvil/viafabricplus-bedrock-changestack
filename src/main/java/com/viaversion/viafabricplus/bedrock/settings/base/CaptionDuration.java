/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.settings.base;

import com.viaversion.viafabricplus.api.settings.base.EnumSetting;
import java.util.Locale;
import net.minecraft.network.chat.Component;

public enum CaptionDuration implements EnumSetting.EnumValue {
    ONE_SECOND(1000), ONE_AND_A_HALF_SECONDS(1500), TWO_SECONDS(2000), TWO_AND_A_HALF_SECONDS(2500),
    THREE_SECONDS(3000), THREE_AND_A_HALF_SECONDS(3500), FOUR_SECONDS(4000);

    private final int millis;

    CaptionDuration(final int millis) { this.millis = millis; }

    public int millis() { return this.millis; }

    @Override
    public Component component() {
        return Component.translatable("bedrock_settings.viafabricplus.caption_duration.seconds",
                String.format(Locale.ROOT, "%.1f", this.millis / 1000F));
    }
}
