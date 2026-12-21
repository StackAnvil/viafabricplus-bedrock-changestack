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
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.joml.Matrix3x2f;

import java.util.IdentityHashMap;
import java.util.Map;

/** A pickup belongs to a specific stack installation, even when two slots show identical items. */
final class NativeInventoryPickup {
    private record Pickup(ItemStack stack, long start, boolean block) {}

    record Transform(float width, float height, float pivotY) {
        static final Transform IDENTITY = new Transform(1F, 1F, 8F);

        void apply(final Matrix3x2f pose) {
            if (this != IDENTITY) pose.translate(8F, pivotY).scale(width, height).translate(-8F, -pivotY);
        }
    }

    private static boolean blockModel(final ItemStack stack) {
        if (!(stack.getItem() instanceof BlockItem)) return false;
        // A door or flower is a BlockItem too, but its GUI model is a sprite.
        final var client = Minecraft.getInstance();
        final var model = new ItemStackRenderState();
        client.getItemModelResolver().updateForTopItem(model, stack, ItemDisplayContext.GUI, client.level, client.player, 0);
        return model.usesBlockLight();
    }

    private final Map<Slot, Pickup> active = new IdentityHashMap<>();

    void received(final Slot slot, final long now) {
        final var stack = slot.getItem();
        if (stack.isEmpty() || stack.is(Items.SHIELD)) {
            this.active.remove(slot);
        } else {
            this.active.put(slot, new Pickup(stack, now, blockModel(stack)));
        }
    }

    Transform transform(final Slot slot, final NativeUiScene.Node node, final long now) {
        final var pickup = this.active.get(slot);
        if (pickup == null) return Transform.IDENTITY;
        final long elapsed = now - pickup.start;
        if (slot.getItem() != pickup.stack || elapsed >= 200_000_000L || elapsed < 0) {
            this.active.remove(slot);
            return Transform.IDENTITY;
        }
        final var bag = node.get("property_bag");
        final var show = bag != null && bag.isJsonObject() ? bag.getAsJsonObject().get("#show_item_pickup") : null;
        if (show != null && show.isJsonPrimitive() && show.getAsJsonPrimitive().isBoolean() && !show.getAsBoolean()) return Transform.IDENTITY;
        final float progress = Math.max(Math.ulp(1F), (elapsed / 1_000_000L) / 200F);
        return transform(progress, pickup.block);
    }

    static Transform transform(final float progress, final boolean block) {
        final float height = (3F - progress) * 0.5F;
        return block ? new Transform(1F / (2F - progress), height, 16F) : new Transform(height, height, 8F);
    }
}
