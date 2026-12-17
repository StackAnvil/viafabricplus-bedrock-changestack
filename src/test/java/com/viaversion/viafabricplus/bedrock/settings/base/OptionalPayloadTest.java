/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.settings.base;

import com.viaversion.viafabricplus.bedrock.screen.ui.NativeHudPayload;
import io.netty.buffer.Unpooled;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.protocol.common.custom.DiscardedPayload;
import net.raphimc.viabedrock.api.model.NativeHudInputs;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;

class OptionalPayloadTest {
    @Test
    void skipsMalformedUnrequestedSceneWithoutRunningTheHudParser() {
        final var payload = new NativeHudPayload(NativeHudInputs.clear(1, NativeHudInputs.Kind.TITLE));
        final var buffer = new RegistryFriendlyByteBuf(Unpooled.buffer(), RegistryAccess.EMPTY);
        try {
            buffer.writeByte(0xff);
            final var disabled = OptionalPayload.guarded(payload.type(), NativeHudPayload.CODEC, NativeHudPayload.class, () -> false);
            assertInstanceOf(DiscardedPayload.class, disabled.decode(buffer));
            assertEquals(0, buffer.readableBytes());
            final var enabled = OptionalPayload.guarded(payload.type(), NativeHudPayload.CODEC, NativeHudPayload.class, () -> true);
            enabled.encode(buffer, payload);
            assertEquals(payload, enabled.decode(buffer));
        } finally {
            buffer.release();
        }
    }
}
