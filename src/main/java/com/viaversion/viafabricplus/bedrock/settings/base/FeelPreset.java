/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.settings.base;

import com.viaversion.viafabricplus.api.settings.base.BooleanSetting;
import java.util.List;
import java.util.Locale;
import net.minecraft.network.chat.Component;

/**
 * Switches a fixed set of presentation settings together. The preset is not stored: it is
 * derived from the settings, so a manual change to one of them shows as a custom mix.
 */
public enum FeelPreset {
    BEDROCK, JAVA;

    /** A setting that the presets switch, with its value in the Bedrock feel. */
    public record Choice(BooleanSetting setting, boolean bedrockValue) {

        boolean value(final FeelPreset preset) {
            return preset == BEDROCK ? this.bedrockValue : !this.bedrockValue;
        }
    }

    public void apply(final List<Choice> choices) {
        for (final Choice choice : choices) {
            choice.setting().setActive(choice.value(this));
        }
    }

    /** Returns the preset that every choice matches, or null for a custom mix. */
    public static FeelPreset current(final List<Choice> choices) {
        for (final FeelPreset preset : values()) {
            if (choices.stream().allMatch(choice -> choice.setting().isActive() == choice.value(preset))) {
                return preset;
            }
        }
        return null;
    }

    /** Applies the other preset, or the Bedrock feel when the settings form a custom mix. */
    public static void applyNext(final List<Choice> choices) {
        final FeelPreset current = current(choices);
        (current == BEDROCK ? JAVA : BEDROCK).apply(choices);
    }

    public static Component component(final FeelPreset preset) {
        final String key = preset == null ? "custom" : preset.name().toLowerCase(Locale.ROOT);
        return Component.translatable("bedrock_settings.viafabricplus.feel_preset." + key);
    }
}
