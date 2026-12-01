/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.settings.base;

import com.google.gson.JsonObject;
import com.viaversion.viafabricplus.api.settings.base.BooleanSetting;
import java.util.List;
import net.minecraft.network.chat.Component;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FeelPresetTest {

    @Test
    void cyclingSwitchesNativeLooksAndTheInvertedJavaHandTogether() {
        final var nativeScreens = new Toggle(true);
        final var javaHand = new Toggle(false);
        final var choices = List.of(new FeelPreset.Choice(nativeScreens, true), new FeelPreset.Choice(javaHand, false));
        assertEquals(FeelPreset.BEDROCK, FeelPreset.current(choices));

        FeelPreset.applyNext(choices);
        assertFalse(nativeScreens.isActive());
        assertTrue(javaHand.isActive());
        assertEquals(FeelPreset.JAVA, FeelPreset.current(choices));

        FeelPreset.applyNext(choices);
        assertTrue(nativeScreens.isActive());
        assertFalse(javaHand.isActive());
        assertEquals(FeelPreset.BEDROCK, FeelPreset.current(choices));
    }

    @Test
    void aManuallyChangedSettingMakesACustomMixThatCyclesBackToBedrock() {
        final var nativeScreens = new Toggle(true);
        final var nativeNameTags = new Toggle(false);
        final var choices = List.of(new FeelPreset.Choice(nativeScreens, true), new FeelPreset.Choice(nativeNameTags, true));
        assertNull(FeelPreset.current(choices));

        FeelPreset.applyNext(choices);
        assertTrue(nativeScreens.isActive());
        assertTrue(nativeNameTags.isActive());
    }

    private static final class Toggle implements BooleanSetting {
        private boolean active;

        private Toggle(final boolean active) {
            this.active = active;
        }

        @Override public boolean isActive() { return this.active; }
        @Override public void setActive(final boolean active) { this.active = active; }
        @Override public boolean defaultValue() { return true; }
        @Override public Component name() { return Component.empty(); }
        @Override public void write(final JsonObject object) { }
        @Override public void read(final JsonObject object) { }
    }
}
