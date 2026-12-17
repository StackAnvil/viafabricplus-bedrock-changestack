/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.settings.base;

import com.google.gson.JsonObject;
import com.viaversion.viafabricplus.settings.base.BooleanSettingImpl;
import java.util.List;
import net.minecraft.network.chat.Component;

public final class FeelSetting extends BooleanSettingImpl {
    private static final List<String> ORIGINAL_NATIVE = List.of("native_lighting", "native_inventory_screens",
            "screen_animations", "bedrock_fonts", "native_name_tags", "native_sidebar", "allow_camera_shake",
            "native_mouse_sensitivity");
    private final FeelFeature feature;

    public FeelSetting(final FeelFeature feature) {
        super(feature.key(), Component.translatable("bedrock_settings.viafabricplus." + feature.key()), true);
        this.feature = feature;
    }

    public FeelFeature feature() { return this.feature; }

    @Override
    public void read(final JsonObject settings) {
        // Earlier versions stored only the nine individual values. Preserve a complete Java profile on upgrade.
        if (!settings.has(this.feature.key()) && Boolean.TRUE.equals(booleanValue(settings, "always_use_java_hand"))
                && ORIGINAL_NATIVE.stream().allMatch(key -> Boolean.FALSE.equals(booleanValue(settings, key)))) {
            this.setActive(false);
        } else {
            super.read(settings);
        }
    }

    private static Boolean booleanValue(final JsonObject settings, final String key) {
        final var value = settings.get(key);
        return value != null && value.isJsonPrimitive() && value.getAsJsonPrimitive().isBoolean() ? value.getAsBoolean() : null;
    }
}
