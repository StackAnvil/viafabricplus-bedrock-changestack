/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.screen.container;

import com.viaversion.viaversion.libs.gson.JsonElement;
import com.viaversion.viaversion.libs.gson.JsonPrimitive;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.ByteTag;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.IntTag;
import net.minecraft.world.item.ItemStack;
import net.raphimc.viabedrock.protocol.rewriter.ItemDataRewriter;

/** Actual Java damage/count plus the original typed lock byte retained before conversion. */
final class NativeInventoryItemPresentation {
    private NativeInventoryItemPresentation() {}

    static Map<String, JsonElement> values(final ItemStack stack, final boolean cursor, final Boolean showTags) {
        final var custom = stack.get(DataComponents.CUSTOM_DATA);
        final CompoundTag data = custom == null ? new CompoundTag() : custom.copyTag();
        final String identifier = data.getStringOr(ItemDataRewriter.BEDROCK_IDENTIFIER_TAG, "");
        if (stack.has(DataComponents.BUNDLE_CONTENTS) || identifier.equals("minecraft:bundle")
            || identifier.startsWith("minecraft:") && identifier.endsWith("_bundle"))
            throw new IllegalArgumentException("Native bundle storage presentation is not yet supported");
        final int lock = lock(data);
        if (lock != 0 && !stack.isEmpty() && showTags == null)
            throw new IllegalArgumentException("Native locked-item gamerule is unavailable");
        final boolean showLock = !stack.isEmpty() && Boolean.TRUE.equals(showTags);
        final String item = cursor ? "#selected_item_" : "#item_";
        final String selected = cursor ? "#inventory_selected_item_" : "#item_";
        final Map<String, JsonElement> result = new HashMap<>();
        result.put(cursor ? "#inventory_selected_item_stack_count" : "#inventory_stack_count", new JsonPrimitive(stack.getCount()));
        result.put(item + "durability_visible", new JsonPrimitive(stack.isDamageableItem() && stack.isDamaged()));
        result.put(item + "durability_total_amount", new JsonPrimitive(stack.getMaxDamage()));
        result.put(item + "durability_current_amount", new JsonPrimitive(stack.getMaxDamage() - stack.getDamageValue()));
        result.put(selected + "lock_in_inventory", new JsonPrimitive(showLock && lock == 2));
        result.put(selected + "lock_in_slot", new JsonPrimitive(showLock && lock == 1));
        result.put(selected + "lock", new JsonPrimitive(showLock && lock != 0));
        // Unknown storage components stay absent; native progress reads absent visibility as false.
        return Map.copyOf(result);
    }

    static int lock(final CompoundTag custom) {
        final var snapshot = custom.get(ItemDataRewriter.BEDROCK_STACK_TAG);
        if (snapshot == null) return 0;
        if (!(snapshot instanceof CompoundTag stack) || !(stack.get("version") instanceof IntTag version) || version.intValue() != 2)
            throw new IllegalArgumentException("Invalid retained native inventory stack");
        final var userData = stack.get("user_data");
        if (!(userData instanceof CompoundTag tag)) return 0;
        return tag.get("minecraft:item_lock") instanceof ByteTag value ? Byte.toUnsignedInt(value.byteValue()) : 0;
    }
}
