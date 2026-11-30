/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.hud;

import com.viaversion.viafabricplus.bedrock.screen.ui.NativeUiLayout;
import com.viaversion.viafabricplus.bedrock.screen.ui.NativeUiScene;
import com.viaversion.viaversion.libs.gson.JsonArray;
import com.viaversion.viaversion.libs.gson.JsonObject;
import com.viaversion.viaversion.libs.gson.JsonPrimitive;
import java.util.Map;
import java.util.Set;
import net.raphimc.viabedrock.api.resourcepack.ui.HudFactoryUi;
import net.raphimc.viabedrock.api.resourcepack.ui.JsonUiProgram;

final class LocatorBarGeometry {
    private static final Set<String> RENDERERS = Set.of(
            "locator_bar", "horse_jump_renderer", "dash_renderer", "hotbar_slots_renderer");
    private Inputs previous;
    private Geometry geometry;

    Geometry geometry(final JsonUiProgram program, final boolean spectator, final int width, final int height) {
        final var inputs = new Inputs(program, spectator, width, height);
        if (!inputs.equals(this.previous)) {
            this.geometry = resolve(inputs);
            this.previous = inputs;
        }
        return this.geometry;
    }

    void clear() {
        this.previous = null;
    }

    private static Geometry resolve(final Inputs inputs) {
        final float width = LocatorBarProjection.barWidth(inputs.spectator());
        final var fallback = new NativeUiLayout.Rect((inputs.width() - width) / 2, inputs.height() - 30, width, 5);
        if (inputs.program() == null || !inputs.program().customizes("ui/hud_screen.json")) return new Geometry(fallback, 1F);
        final var bindings = new HudFactoryUi("", "", Map.of(
                "$desktop_screen", new JsonPrimitive(true),
                "$pocket_screen", new JsonPrimitive(false),
                "$xp_control_offset", pair(0, -13),
                "#is_spectator_mode", new JsonPrimitive(inputs.spectator()),
                "#hotbar_with_locator_bar", new JsonPrimitive(true),
                "#hotbar_grid_dimensions", pair(9, 1))) {};
        try {
            final var resolution = inputs.program().resolve("hud.exp_progress_bar_and_hotbar", bindings);
            final var root = resolution.root();
            if (root == null || !resolution.missingTemplates().isEmpty()) return new Geometry(fallback, 1F);
            pinHotbar(root);
            final var document = new JsonObject();
            document.addProperty("format", 1);
            document.add("root", root);
            final var scene = NativeUiScene.parse(document, RENDERERS);
            final var box = new NativeUiLayout(node -> new NativeUiLayout.Size(0, 0))
                    .layout(scene.root(), inputs.width(), inputs.height(), Map.of());
            final var locator = locator(box);
            if (locator == null) return Geometry.HIDDEN;
            final var rect = locator.bounds();
            final float alpha = Math.clamp(locator.node().number("alpha", 1F), 0F, 1F);
            // Align the authored subtree with the existing Java HUD origin.
            return new Geometry(new NativeUiLayout.Rect(rect.x(), rect.y() + 1, rect.width(), rect.height()), alpha);
        } catch (final RuntimeException unsupported) {
            return new Geometry(fallback, 1F);
        }
    }

    private static void pinHotbar(final JsonObject node) {
        if (node.has("name") && node.get("name").getAsString().equals("hotbar")) {
            // The subtree has no live item collection. Use the dimensions of the nine default slots.
            node.add("size", pair(182, 22));
            return;
        }
        final var children = node.getAsJsonArray("children");
        if (children != null) children.forEach(child -> pinHotbar(child.getAsJsonObject()));
    }

    private static NativeUiLayout.Box locator(final NativeUiLayout.Box box) {
        if (box.node().string("renderer", "").equals("locator_bar")) return box;
        for (final var child : box.children()) {
            final var found = locator(child);
            if (found != null) return found;
        }
        return null;
    }

    private static JsonArray pair(final int first, final int second) {
        final var values = new JsonArray(2);
        values.add(first);
        values.add(second);
        return values;
    }

    record Geometry(NativeUiLayout.Rect bounds, float alpha) {
        private static final Geometry HIDDEN = new Geometry(new NativeUiLayout.Rect(0, 0, 0, 0), 0F);
    }

    private record Inputs(JsonUiProgram program, boolean spectator, int width, int height) {}
}
