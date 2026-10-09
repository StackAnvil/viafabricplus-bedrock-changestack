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

public record NativeContainerFamiliesPayload(NativeContainerMessage message)
        implements CustomPacketPayload {
    public static final Type<NativeContainerFamiliesPayload> TYPE =
            new Type<>(Identifier.parse(NativeContainerMessage.FAMILIES_CHANNEL));
    public static final StreamCodec<RegistryFriendlyByteBuf, NativeContainerFamiliesPayload> CODEC =
            CustomPacketPayload.codec(
                    (payload, buffer) ->
                            NativeContainerMessage.FAMILIES_TYPE.write(buffer, payload.message),
                    buffer ->
                            new NativeContainerFamiliesPayload(
                                    NativeContainerMessage.FAMILIES_TYPE.read(buffer)));

    @Override
    public Type<NativeContainerFamiliesPayload> type() {
        return TYPE;
    }
}
