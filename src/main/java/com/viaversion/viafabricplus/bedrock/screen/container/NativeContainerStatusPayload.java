/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.screen.container;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.raphimc.viabedrock.api.model.NativeContainerStatus;

public record NativeContainerStatusPayload(NativeContainerStatus status)
        implements CustomPacketPayload {
    public static final Type<NativeContainerStatusPayload> TYPE =
            new Type<>(Identifier.parse(NativeContainerStatus.CHANNEL));
    public static final StreamCodec<RegistryFriendlyByteBuf, NativeContainerStatusPayload> CODEC =
            CustomPacketPayload.codec(
                    (payload, buffer) -> NativeContainerStatus.TYPE.write(buffer, payload.status),
                    buffer ->
                            new NativeContainerStatusPayload(
                                    NativeContainerStatus.TYPE.read(buffer)));

    @Override
    public Type<NativeContainerStatusPayload> type() {
        return TYPE;
    }
}
