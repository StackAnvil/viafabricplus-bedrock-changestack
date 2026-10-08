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
import net.raphimc.viabedrock.api.model.NativeContainerMessage;

public record NativeContainerCurrentPayload(NativeContainerMessage message)
        implements CustomPacketPayload {
    public static final Type<NativeContainerCurrentPayload> TYPE =
            new Type<>(Identifier.parse(NativeContainerMessage.CURRENT_CHANNEL));
    public static final StreamCodec<RegistryFriendlyByteBuf, NativeContainerCurrentPayload> CODEC =
            CustomPacketPayload.codec(
                    (payload, buffer) ->
                            NativeContainerMessage.CURRENT_TYPE.write(buffer, payload.message),
                    buffer ->
                            new NativeContainerCurrentPayload(
                                    NativeContainerMessage.CURRENT_TYPE.read(buffer)));

    @Override
    public Type<NativeContainerCurrentPayload> type() {
        return TYPE;
    }
}
