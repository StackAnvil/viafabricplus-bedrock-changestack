/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.render;

import io.netty.buffer.Unpooled;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.raphimc.viabedrock.api.model.NativeActorMessage;
import net.raphimc.viabedrock.protocol.data.enums.bedrock.ActorFlags;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

final class NativeActorColorPayloadTest {
    @Test
    void decodesNativeColorsAndReplacesThemWithUnknownContextOnLegacyPayloads() {
        final var uuid = UUID.randomUUID();
        final var snapshot = new NativeActorMessage.Snapshot(uuid, UUID.randomUUID(), false, 91,
                "minecraft:cat", "", .4F, Set.of(ActorFlags.BABY), 0, 0, null, Map.of(), -7L, 0L,
                Map.of(), new NativeActorMessage.Colors(14, 0));
        final var bytes = new RegistryFriendlyByteBuf(Unpooled.buffer(), RegistryAccess.EMPTY);
        BedrockActorState.clear();
        try {
            NativeActorColorPayload.CODEC.encode(bytes, new NativeActorColorPayload(snapshot));
            final var received = NativeActorColorPayload.CODEC.decode(bytes);
            assertEquals(snapshot, received.message());
            BedrockActorState.apply(received.message(), null);
            final var colored = BedrockActorState.state(uuid);
            assertEquals(snapshot.colors(), colored.colors());
            bytes.clear();
            NativeActorMetadataPayload.CODEC.encode(bytes, new NativeActorMetadataPayload(snapshot));
            final var legacy = NativeActorMetadataPayload.CODEC.decode(bytes);
            BedrockActorState.apply(legacy.message(), null);
            assertNull(BedrockActorState.state(uuid).colors());
            assertEquals(snapshot.colors(), colored.colors());
            bytes.clear();
            NativeActorColorPayload.CODEC.encode(bytes, received);
            BedrockActorState.apply(NativeActorColorPayload.CODEC.decode(bytes).message(), null);
            assertEquals(snapshot, BedrockActorState.state(uuid));
        } finally {
            bytes.release();
            BedrockActorState.clear();
        }
    }
}
