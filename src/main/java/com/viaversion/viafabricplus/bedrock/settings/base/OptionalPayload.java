/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.settings.base;

import java.util.function.BooleanSupplier;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.DiscardedPayload;

/** Fabric's codec registry is global, even for channels we never advertise on this connection. */
public final class OptionalPayload {
    private OptionalPayload() {}

    public static <T extends CustomPacketPayload> void register(final CustomPacketPayload.Type<T> type,
            final StreamCodec<RegistryFriendlyByteBuf, T> codec, final Class<T> payload, final BooleanSupplier enabled) {
        PayloadTypeRegistry.clientboundPlay().register(new CustomPacketPayload.Type<>(type.id()), guarded(type, codec, payload, enabled));
    }

    static <T extends CustomPacketPayload> StreamCodec<RegistryFriendlyByteBuf, CustomPacketPayload> guarded(
            final CustomPacketPayload.Type<T> type, final StreamCodec<RegistryFriendlyByteBuf, T> codec,
            final Class<T> payload, final BooleanSupplier enabled) {
        return StreamCodec.of((buffer, value) -> codec.encode(buffer, payload.cast(value)), buffer -> {
            if (enabled.getAsBoolean()) return codec.decode(buffer);
            buffer.skipBytes(buffer.readableBytes());
            return new DiscardedPayload(type.id());
        });
    }
}
