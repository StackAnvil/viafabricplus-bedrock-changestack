/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.input;

import com.viaversion.viafabricplus.bedrock.appearance.BedrockItemMetadata;
import java.util.Objects;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

/** Keeps a native use cycle attached to its definition, rather than its Java carrier. */
public final class BedrockUsedItem {
    private BedrockUsedItem() {
    }

    public static boolean matches(final ItemStack held, final ItemStack active) {
        return ItemStack.isSameItem(held, active) && Objects.equals(
                BedrockItemMetadata.get(held.get(DataComponents.CUSTOM_DATA)).identifier(),
                BedrockItemMetadata.get(active.get(DataComponents.CUSTOM_DATA)).identifier());
    }

    /** Native also ends the cycle when its hand's inventory slot changes, even to an identical stack. */
    public static boolean continues(final ItemStack held, final ItemStack active, final int useSlot, final int currentSlot) {
        return useSlot == currentSlot && matches(held, active);
    }

    /** Returns the inventory slot that owns a hand's use cycle; the offhand ignores hotbar selection. */
    public static int slot(final InteractionHand hand, final int selectedSlot) {
        return hand == InteractionHand.OFF_HAND ? Inventory.SLOT_OFFHAND : selectedSlot;
    }
}
