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

public record NativeContainerWorkstationsPayload(NativeContainerMessage message)
        implements CustomPacketPayload {
    public static final Type<NativeContainerWorkstationsPayload> TYPE =
            new Type<>(Identifier.parse(NativeContainerMessage.WORKSTATIONS_CHANNEL));
    public static final StreamCodec<RegistryFriendlyByteBuf, NativeContainerWorkstationsPayload> CODEC =
            CustomPacketPayload.codec(
                    (payload, buffer) ->
                            NativeContainerMessage.WORKSTATIONS_TYPE.write(buffer, payload.message),
                    buffer ->
                            new NativeContainerWorkstationsPayload(
                                    NativeContainerMessage.WORKSTATIONS_TYPE.read(buffer)));

    @Override
    public Type<NativeContainerWorkstationsPayload> type() {
        return TYPE;
    }
}
