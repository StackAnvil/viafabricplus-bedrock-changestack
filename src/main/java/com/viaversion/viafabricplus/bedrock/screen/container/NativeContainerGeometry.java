/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.screen.container;

import com.viaversion.viafabricplus.bedrock.screen.ui.NativeUiLayout;
import com.viaversion.viafabricplus.bedrock.screen.ui.NativeUiPresentation;
import com.viaversion.viafabricplus.bedrock.screen.ui.NativeUiScene;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** One authored, clipped slot rectangle for drawing, tooltip picking and every vanilla menu event. */
final class NativeContainerGeometry {
    private final List<SlotRegion> slots;
    private final Set<Integer> registered = new HashSet<>();

    NativeContainerGeometry(final List<NativeUiPresentation.Draw> draws, final int slotCount) {
        final List<SlotRegion> regions = new ArrayList<>();
        for (final var draw : draws) {
            final var box = draw.box();
            final var node = box.node();
            validateActions(node);
            if (!node.properties().has("inventory_actions")
                    || !node.properties().has("inventory_slot")) continue;
            final int slot = node.properties().get("inventory_slot").getAsInt();
            if (slot < 0 || slot >= slotCount)
                throw new IllegalArgumentException("Invalid native inventory slot");
            // A mapped control remains registered while its entrance animation has zero extent.
            // Pointer regions below still require visible, non-empty geometry.
            this.registered.add(slot);
            if (draw.enabled() && draw.alpha() > 0 && box.visibleBounds().width() > 0 && box.visibleBounds().height() > 0)
                regions.add(new SlotRegion(slot, box.bounds(), box.clip(), box.layer()));
        }
        regions.sort(Comparator.comparingDouble(SlotRegion::layer).reversed());
        this.slots = List.copyOf(regions);
    }

    private static void validateActions(final NativeUiScene.Node node) {
        if (!node.type().equals("button") || !node.properties().has("button_mappings")) return;
        final Set<String> supported = new HashSet<>();
        if (node.properties().has("inventory_actions")) {
            for (final var action : node.properties().getAsJsonArray("inventory_actions"))
                supported.add(action.getAsJsonObject().get("to_button_id").getAsString());
        }
        if (node.string("inventory_command", "").equals("close")) {
            supported.add("button.menu_exit");
            supported.add("button.try_menu_exit");
        }
        for (final var element : node.properties().getAsJsonArray("button_mappings")) {
            final var mapping = element.getAsJsonObject();
            final var ignored = mapping.get("ignored");
            if (ignored != null && ignored.isJsonPrimitive() && ignored.getAsJsonPrimitive().isBoolean() && ignored.getAsBoolean()) continue;
            final var action = mapping.get("to_button_id");
            if (action != null && !action.getAsString().isEmpty() && !supported.contains(action.getAsString()))
                throw new IllegalArgumentException("Unsupported native inventory button action");
        }
    }

    int hovered(final double x, final double y) {
        for (final var region : this.slots) if (region.contains(x, y)) return region.slot;
        return -1;
    }

    boolean contains(final int slot, final double x, final double y) {
        for (final var region : this.slots) if (region.slot == slot && region.contains(x, y)) return true;
        return false;
    }

    void requireAuthoredCoverage(final Set<Integer> requiredSlots, final int slotCount) {
        if (requiredSlots.isEmpty()) {
            throw new IllegalArgumentException("Native inventory has no actionable slots");
        }
        for (final int slot : requiredSlots) {
            if (slot < 0 || slot >= slotCount) {
                throw new IllegalArgumentException("Invalid authored inventory slot");
            }
            if (!this.registered.contains(slot)) {
                throw new IllegalArgumentException(
                        "Native inventory has an inaccessible authored slot");
            }
        }
    }

    void requireComplete(final int slotCount) {
        for (int slot = 0; slot < slotCount; slot++) {
            if (!this.registered.contains(slot))
                throw new IllegalArgumentException("Native inventory has inaccessible slots");
        }
    }

    record SlotRegion(int slot, NativeUiLayout.Rect bounds, NativeUiLayout.Rect clip, float layer) {
        boolean contains(final double x, final double y) { return this.bounds.intersect(this.clip).contains(x, y); }
    }
}
