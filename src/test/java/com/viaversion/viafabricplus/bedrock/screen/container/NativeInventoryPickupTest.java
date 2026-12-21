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
import net.minecraft.SharedConstants;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;

final class NativeInventoryPickupTest {
    @Test
    void replacementCancelsPickupEvenWhenTheNewStackLooksIdentical() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
        final var holder = Items.APPLE.builtInRegistryHolder();
        if (!holder.areComponentsBound()) holder.bindComponents(DataComponentMap.EMPTY);
        final var slot = new Slot(new SimpleContainer(1), 0, 0, 0, Slot.Section.CONTAINER);
        slot.set(new ItemStack(Items.APPLE));
        final var animation = new NativeInventoryPickup();
        final var node = NativeUiScene.parse("""
                {"format":1,"root":{"type":"custom","renderer":"inventory_item_renderer","property_bag":{"#show_item_pickup":true}}}
                """, Set.of("inventory_item_renderer")).root();
        animation.received(slot, 0);
        assertEquals(1.5F, animation.scale(slot, node, 0));
        assertEquals(1.25F, animation.scale(slot, node, 100_999_999));
        node.get("property_bag").getAsJsonObject().addProperty("#show_item_pickup", false);
        assertEquals(1F, animation.scale(slot, node, 101_000_000));
        node.get("property_bag").getAsJsonObject().remove("#show_item_pickup");
        slot.set(new ItemStack(Items.APPLE));
        assertEquals(1F, animation.scale(slot, node, 120_000_000));
        animation.received(slot, 120_000_000);
        assertEquals(1.25F, animation.scale(slot, node, 220_000_000));
        assertEquals(1F, animation.scale(slot, node, 320_000_000));
    }
}
