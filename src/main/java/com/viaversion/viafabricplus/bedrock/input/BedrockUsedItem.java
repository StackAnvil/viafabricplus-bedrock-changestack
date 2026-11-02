/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.input;

import com.viaversion.viafabricplus.bedrock.appearance.BedrockItemMetadata;
import java.util.Objects;
import net.minecraft.core.component.DataComponents;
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
}
