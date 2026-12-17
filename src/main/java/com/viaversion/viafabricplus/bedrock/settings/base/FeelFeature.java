/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.settings.base;

import com.viaversion.viafabricplus.bedrock.ViaFabricPlusBedrock;
import java.util.EnumSet;
import java.util.Locale;
import java.util.function.BiConsumer;
import java.util.function.Predicate;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;

/** A receiver advertises its channel to ViaBedrock. Keep the corresponding renderer in sync until disconnect. */
public enum FeelFeature {
    NATIVE_HOTBAR(false),
    NATIVE_LOCATOR,
    NATIVE_TITLES,
    NATIVE_ACTIONBAR,
    NATIVE_CHAT,
    NATIVE_SIDEBAR,
    NATIVE_BOSS_BARS,
    NATIVE_STATUS_LINES(false),
    NATIVE_DEATH_SCREEN,
    NATIVE_INVENTORY_SCREENS,
    NATIVE_CUSTOM_ENTITIES,
    NATIVE_WORLD_ACTORS(false),
    NATIVE_PLAYER_SKINS,
    NATIVE_ATTACHABLES(false),
    NATIVE_PLAYER_ANIMATIONS(false),
    NATIVE_ANIMATIONS,
    NATIVE_EMOTES,
    NATIVE_SOUNDS,
    NATIVE_PARTICLES,
    NATIVE_FOG;

    public static final Session SESSION = new Session();
    private final boolean reconnect;

    FeelFeature() { this(true); }

    FeelFeature(final boolean reconnect) { this.reconnect = reconnect; }

    public String key() { return name().toLowerCase(Locale.ROOT); }

    public boolean reconnect() { return this.reconnect; }

    public boolean enabled() {
        final var addon = ViaFabricPlusBedrock.impl();
        if (addon == null || addon.settings() == null) return true;
        final var settings = addon.settings();
        return SESSION.enabled(this, settings::configured);
    }

    public void onInit(final BiConsumer<ClientPacketListener, Minecraft> register) {
        ClientPlayConnectionEvents.INIT.register((listener, client) -> {
            if (enabled()) register.accept(listener, client);
        });
    }

    public static final class Session {
        private record Snapshot(Object connection, EnumSet<FeelFeature> selected) {}
        private volatile Snapshot active;

        public void begin(final Object connection, final Predicate<FeelFeature> configured) {
            if (this.active != null && this.active.connection == connection) return;
            final var selected = EnumSet.noneOf(FeelFeature.class);
            for (final var feature : values()) {
                if (feature.reconnect && configured.test(feature)) selected.add(feature);
            }
            this.active = new Snapshot(connection, selected);
        }

        public void end(final Object connection) {
            if (this.active != null && this.active.connection == connection) this.active = null;
        }

        public boolean enabled(final FeelFeature feature, final Predicate<FeelFeature> configured) {
            final var current = this.active;
            return feature.reconnect && current != null ? current.selected.contains(feature) : configured.test(feature);
        }

        public boolean pending(final Predicate<FeelFeature> configured) {
            for (final var feature : values()) {
                if (feature.reconnect && enabled(feature, configured) != configured.test(feature)) return true;
            }
            return false;
        }
    }
}
