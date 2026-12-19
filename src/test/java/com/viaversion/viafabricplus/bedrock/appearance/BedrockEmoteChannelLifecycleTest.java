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

package com.viaversion.viafabricplus.bedrock.appearance;

import com.google.gson.JsonParser;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.SharedConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

final class BedrockEmoteChannelLifecycleTest {
    @BeforeAll
    static void bootstrap() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    @Test
    void renewsOnlyTheCurrentActionChannelWithoutResumingOldOrStoppingRemotePlayback() throws Exception {
        final var client = mock(Minecraft.class);
        final var listener = mock(ClientPacketListener.class);
        when(client.getConnection()).thenReturn(listener);
        client.player = mock(LocalPlayer.class);
        final UUID local = UUID.randomUUID(), remote = UUID.randomUUID();
        when(client.player.getUUID()).thenReturn(local);
        final var animation = BedrockBoneAnimation.parse(JsonParser.parseString("""
                {"loop":true,"animation_length":10,"bones":{"root":{"position":[0,1,0]}}}
                """).getAsJsonObject());
        final var emote = new BedrockEmotes.Emote(UUID.randomUUID(), animation, BedrockEmoteMessages.read(Map.of()));
        final var channels = List.of(NativeEmoteActionPayload.TYPE.id());
        try (final var networking = mockStatic(ClientPlayNetworking.class)) {
            networking.when(() -> ClientPlayNetworking.canSend(NativeEmoteActionPayload.TYPE)).thenReturn(true);
            BedrockEmotePlayback.start(local, emote, System.nanoTime(), 200);
            BedrockEmotePlayback.start(remote, emote, System.nanoTime(), 200);
            BedrockEmotePlayback.channelsChanged(client, mock(ClientPacketListener.class), channels, false);
            BedrockEmotePlayback.channelsChanged(client, listener, List.of(NativeEmotePayload.TYPE.id()), false);
            assertTrue(BedrockEmotePlayback.playing(local));
            assertTrue(BedrockEmotePlayback.playing(remote));
            // Renewal can arrive before the next emote tick, so withdrawal must retire playback now.
            BedrockEmotePlayback.channelsChanged(client, listener, channels, false);
            BedrockEmotePlayback.channelsChanged(client, listener, channels, true);
            assertFalse(BedrockEmotePlayback.playing(local));
            assertTrue(BedrockEmotePlayback.playing(remote));

            BedrockEmotePlayback.start(local, emote, System.nanoTime(), 200);
            BedrockEmotePlayback.channelsChanged(client, listener, channels, true);
            assertTrue(BedrockEmotePlayback.playing(local));
            assertTrue(BedrockEmotePlayback.playing(remote));
            networking.when(() -> ClientPlayNetworking.canSend(NativeEmoteActionPayload.TYPE)).thenReturn(false);
            BedrockEmotePlayback.channelsChanged(client, listener, channels, false);
            assertFalse(BedrockEmotePlayback.playing(local));
            assertTrue(BedrockEmotePlayback.playing(remote));
        } finally {
            for (final UUID player : List.of(local, remote)) {
                BedrockEmotePlayback.sample(player, Vec3.ZERO, Map.of(), false, _ -> {}, _ -> {});
                BedrockEmotePlayback.sample(player, new Vec3(1, 0, 0), Map.of(), false, _ -> {}, _ -> {});
            }
        }
    }

    @Test
    void emptyAndInvalidWheelSlotsHaveNoEmoteWhileValidSlotsKeepTheirPackId() {
        final UUID emote = UUID.fromString("4c8ae710-df2e-47cd-814d-cc7bf21a3d67");
        final UUID[] ids = BedrockEmotePlayback.wheelIds(List.of("", "not-an-emote", emote + "/variant", emote.toString()));
        assertArrayEquals(new UUID[]{null, null, emote, emote}, ids);
        assertArrayEquals(new UUID[4], BedrockEmotePlayback.wheelIds(List.of("")), "A short wheel leaves its remaining slots empty");
    }
}
