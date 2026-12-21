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

package com.viaversion.viafabricplus.bedrock.screen.ui;

import com.google.gson.JsonElement;
import com.viaversion.viafabricplus.bedrock.injection.access.IBedrockGuiItemStyle;
import com.viaversion.viafabricplus.bedrock.screen.container.NativeInventoryItemStyle;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.raphimc.viabedrock.protocol.BedrockProtocol;
import net.raphimc.viabedrock.protocol.data.BedrockMappingData;
import net.raphimc.viabedrock.protocol.model.SavedItemStack;

/** Static item controls can appear anywhere. Live stacks still belong to their host. */
public final class NativeUiItem {
    public static final String RENDERER = "inventory_item_renderer";

    private NativeUiItem() {}

    static Integer packed(final JsonElement bound, final JsonElement bag) {
        final var value = bound != null ? bound : bag != null && bag.isJsonObject() ? bag.getAsJsonObject().get("#item_id_aux") : null;
        if (value == null || !value.isJsonPrimitive() || !value.getAsJsonPrimitive().isNumber()) return null;
        try {
            return Integer.valueOf(value.getAsString());
        } catch (final NumberFormatException invalid) {
            return null;
        }
    }

    static BedrockMappingData.JavaItemMapping mapping(final BedrockMappingData mappings, final int packed) {
        final int id = packed >> 16;
        // The high bit of the low word is a separate render flag.
        final int auxiliary = packed & 0x7FFF;
        if (id > 255) {
            final String name = SavedItemStack.legacyIdentifier((short) id);
            final var variants = name == null ? null : mappings.getBedrockToJavaMetaItems().get(name);
            return variants == null ? null : variants.getOrDefault(auxiliary, variants.get(null));
        }

        // Block IDs above 255 use negative item IDs. Resolve state before choosing an item variant.
        final int block = id < 0 ? 255 - id : id;
        final var states = mappings.getBedrockLegacyBlockStates();
        final var state = states == null || auxiliary > 63 ? null : states.get(block << 6 | auxiliary);
        final String name = state == null ? mappings.getBedrockLegacyBlocks().inverse().get(block) : state.namespacedIdentifier();
        final var variants = name == null ? null : mappings.getBedrockToJavaBlockItems().get(name);
        if (variants == null) return null;
        if (state != null && variants.containsKey(state)) return variants.get(state);
        // Some modern blocks have no legacy state. Only use an unambiguous default.
        if (auxiliary != 0 || variants.isEmpty()) return null;
        final var first = variants.values().iterator().next();
        return variants.values().stream().allMatch(first::equals) ? first : null;
    }

    public static boolean drawAuthored(final GuiGraphicsExtractor graphics, final NativeUiLayout.Box box, final float alpha) {
        final Integer packed = packed(box.node().get("item_id_aux"), box.node().get("property_bag"));
        if (packed == null) return false;
        if (packed == -1 || packed == 0) return true;
        final var mapping = mapping(BedrockProtocol.MAPPINGS, packed);
        if (mapping == null) throw new IllegalArgumentException("Unknown inventory_item_renderer ID " + (packed >> 16) + " aux " + (packed & 0x7FFF));
        draw(graphics, box, new ItemStack(BuiltInRegistries.ITEM.getValue(Identifier.parse(mapping.identifier()))), alpha);
        return true;
    }

    public static void draw(final GuiGraphicsExtractor graphics, final NativeUiLayout.Box box, final ItemStack stack, final float alpha) {
        graphics.pose().pushMatrix();
        try {
            graphics.pose().translate(box.bounds().x(), box.bounds().y());
            graphics.pose().scale(box.bounds().width() / 16, box.bounds().height() / 16);
            NativeInventoryItemStyle.extract((IBedrockGuiItemStyle) graphics, NativeInventoryItemStyle.from(box.node(), alpha),
                    () -> graphics.item(stack, 0, 0));
        } finally {
            graphics.pose().popMatrix();
        }
    }
}
