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
