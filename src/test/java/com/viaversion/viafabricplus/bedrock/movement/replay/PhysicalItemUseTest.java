/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.movement.replay;

import net.minecraft.SharedConstants;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

final class PhysicalItemUseTest {
    @BeforeAll
    static void initializeGame() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
        if (!Items.APPLE.builtInRegistryHolder().areComponentsBound()) {
            Items.APPLE.builtInRegistryHolder().bindComponents(DataComponentMap.EMPTY);
        }
    }

    @Test
    void ownsTheMovementObservationWhileLiveConsumptionAndReplayedReadersChangeTheirStacks() {
        final ItemStack live = new ItemStack(Items.APPLE, 4);
        final var input = new PhysicalItemUse(true, InteractionHand.OFF_HAND, 7, (byte) 3, live);
        live.shrink(1);
        assertEquals(4, input.item().getCount());
        input.item().shrink(2);
        assertEquals(4, input.item().getCount());
        assertEquals(3, live.getCount());
        assertEquals(7, input.remaining());
        assertEquals(InteractionHand.OFF_HAND, input.hand());
    }
}
