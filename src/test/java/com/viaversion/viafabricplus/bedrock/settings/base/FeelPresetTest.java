/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.settings.base;

import com.google.gson.JsonObject;
import com.viaversion.viafabricplus.api.settings.base.BooleanSetting;
import java.util.EnumSet;
import java.util.List;
import net.minecraft.network.chat.Component;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FeelPresetTest {
    @Test
    void upgradingJavaFeelKeepsNewFeaturesOffAndRespectsAnExplicitOverride() {
        final var profile = new JsonObject();
        profile.addProperty("always_use_java_hand", true);
        for (final var key : List.of("native_lighting", "native_inventory_screens", "screen_animations", "bedrock_fonts",
                "native_name_tags", "native_sidebar", "allow_camera_shake", "native_mouse_sensitivity")) {
            profile.addProperty(key, false);
        }
        final var titles = new FeelSetting(FeelFeature.NATIVE_TITLES);
        titles.read(profile);
        assertFalse(titles.isActive());
        titles.setActive(true);
        titles.write(profile);
        final var restored = new FeelSetting(FeelFeature.NATIVE_TITLES);
        restored.read(profile);
        assertTrue(restored.isActive());
        profile.addProperty("native_sidebar", true);
        final var mixed = new FeelSetting(FeelFeature.NATIVE_HOTBAR);
        mixed.read(profile);
        assertTrue(mixed.isActive());
    }

    @Test
    void mixedPresentationStaysNegotiatedUntilReconnectAndRevertingClearsTheWarning() {
        final var session = new FeelFeature.Session();
        final var selected = EnumSet.of(FeelFeature.NATIVE_TITLES, FeelFeature.NATIVE_HOTBAR);
        final var first = new Object();
        session.begin(first, selected::contains);
        selected.clear();
        selected.add(FeelFeature.NATIVE_CUSTOM_ENTITIES);
        session.begin(first, selected::contains);
        assertTrue(session.enabled(FeelFeature.NATIVE_TITLES, selected::contains));
        assertFalse(session.enabled(FeelFeature.NATIVE_CUSTOM_ENTITIES, selected::contains));
        assertFalse(session.enabled(FeelFeature.NATIVE_HOTBAR, selected::contains));
        assertTrue(session.pending(selected::contains));
        selected.clear();
        selected.add(FeelFeature.NATIVE_TITLES);
        assertFalse(session.pending(selected::contains));

        selected.clear();
        session.begin(new Object(), selected::contains);
        session.end(first);
        selected.add(FeelFeature.NATIVE_TITLES);
        assertFalse(session.enabled(FeelFeature.NATIVE_TITLES, selected::contains));
        assertTrue(session.pending(selected::contains));
    }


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
