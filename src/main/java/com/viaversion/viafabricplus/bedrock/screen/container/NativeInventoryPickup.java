/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2021-2026 the original authors
 *                         - Florian Reuth <git@florianreuth.de>
 *                         - RK_01/RaphiMC
 * Copyright (C) 2023-2026 ViaVersion and contributors
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>.
 */

package com.viaversion.viafabricplus.bedrock.screen.container;

import com.viaversion.viafabricplus.bedrock.screen.ui.NativeUiScene;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.IdentityHashMap;
import java.util.Map;

/** A pickup belongs to a specific stack installation, even when two slots show identical items. */
final class NativeInventoryPickup {
    private record Pickup(ItemStack stack, long start) {}

    private final Map<Slot, Pickup> active = new IdentityHashMap<>();

    void received(final Slot slot, final long now) {
        final var stack = slot.getItem();
        if (stack.isEmpty() || stack.getItem() instanceof BlockItem || stack.is(Items.SHIELD)) {
            this.active.remove(slot);
        } else {
            this.active.put(slot, new Pickup(stack, now));
        }
    }

    float scale(final Slot slot, final NativeUiScene.Node node, final long now) {
        final var pickup = this.active.get(slot);
        if (pickup == null) return 1F;
        final long elapsed = now - pickup.start;
        if (slot.getItem() != pickup.stack || elapsed >= 200_000_000L || elapsed < 0) {
            this.active.remove(slot);
            return 1F;
        }
        final var bag = node.get("property_bag");
        final var show = bag != null && bag.isJsonObject() ? bag.getAsJsonObject().get("#show_item_pickup") : null;
        if (show != null && show.isJsonPrimitive() && show.getAsJsonPrimitive().isBoolean() && !show.getAsBoolean()) return 1F;
        final float progress = Math.max(Math.ulp(1F), (elapsed / 1_000_000L) / 200F);
        return (3F - progress) * 0.5F;
    }
}
