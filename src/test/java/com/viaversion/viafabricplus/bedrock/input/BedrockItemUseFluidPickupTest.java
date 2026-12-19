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

package com.viaversion.viafabricplus.bedrock.input;

import com.viaversion.viafabricplus.bedrock.MinecraftFixture;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.SharedConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.raphimc.viabedrock.protocol.rewriter.ItemDataRewriter;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

final class BedrockItemUseFluidPickupTest {
    @BeforeAll
    static void initializeGame() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
        for (final Item item : new Item[]{Items.BUCKET, Items.WATER_BUCKET}) {
            if (!item.builtInRegistryHolder().areComponentsBound()) item.builtInRegistryHolder().bindComponents(DataComponentMap.EMPTY);
        }
    }

    @Test
    void aHeldUseWaitsTheBuildDelayAfterABucketPicksUpWater() throws Exception {
        final var game = mock(Minecraft.class);
        final var player = mock(LocalPlayer.class);
        when(player.getOffhandItem()).thenReturn(ItemStack.EMPTY);
        Minecraft.class.getField("player").set(game, player);
        Minecraft.class.getField("gameMode").set(game, mock(MultiPlayerGameMode.class));
        when(game.getConnection()).thenReturn(mock(ClientPacketListener.class));
        final var tag = new CompoundTag();
        tag.putString(ItemDataRewriter.BEDROCK_IDENTIFIER_TAG, "minecraft:bucket");
        tag.putBoolean(ItemDataRewriter.BEDROCK_AIR_USE_TAG, false);
        final var bucket = new ItemStack(Items.BUCKET);
        bucket.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
        try (final var singleton = MinecraftFixture.use(game);
             final var permissions = mockStatic(BedrockInputPermissions.class);
             final var network = mockStatic(ClientPlayNetworking.class)) {
            permissions.when(BedrockInputPermissions::isBedrockConnection).thenReturn(true);
            network.when(() -> ClientPlayNetworking.canSend(BlockUsePayload.TYPE)).thenReturn(true);
            network.when(() -> ClientPlayNetworking.canSend(BlockUsePredictionPayload.TYPE)).thenReturn(true);
            try {
                // The pressed bucket targets the ground below shallow water, so Java routes it as an air use that
                // forwards the water block use. The server answers with a water bucket in the hand.
                when(player.getMainHandItem()).thenReturn(bucket);
                BedrockItemUse.begin(true);
                assertTrue(BedrockItemUse.beginAirUse(InteractionHand.MAIN_HAND, bucket));
                BedrockItemUse.pickedUpFluid();
                BedrockItemUse.airResult(InteractionHand.MAIN_HAND);
                when(player.getMainHandItem()).thenReturn(new ItemStack(Items.WATER_BUCKET));
                BedrockItemUse.attempted();
                // The next frame must not repeat the use on the ground, which would place the water back.
                assertFalse(BedrockItemUse.frameReady());
            } finally {
                BedrockItemUse.release();
            }
        }
    }
}
