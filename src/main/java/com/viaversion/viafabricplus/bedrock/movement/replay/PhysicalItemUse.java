/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.movement.replay;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;

/** Movement observes item use; replay never rewinds the live consumption cycle or its inventory. */
public record PhysicalItemUse(boolean active, InteractionHand hand, int remaining, byte flags, ItemStack item) {
    public PhysicalItemUse {
        item = item.copy();
    }

    @Override
    public ItemStack item() {
        return this.item.copy();
    }
}
