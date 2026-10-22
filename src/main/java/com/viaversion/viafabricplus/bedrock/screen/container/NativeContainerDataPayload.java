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
import net.raphimc.viabedrock.api.model.NativeContainerData;

public record NativeContainerDataPayload(NativeContainerData data)
        implements CustomPacketPayload {
    public static final Type<NativeContainerDataPayload> TYPE =
            new Type<>(Identifier.parse(NativeContainerData.CHANNEL));
    public static final StreamCodec<RegistryFriendlyByteBuf, NativeContainerDataPayload> CODEC =
            CustomPacketPayload.codec(
                    (payload, buffer) ->
                            NativeContainerData.TYPE.write(buffer, payload.data),
                    buffer ->
                            new NativeContainerDataPayload(
                                    NativeContainerData.TYPE.read(buffer)));

    @Override
    public Type<NativeContainerDataPayload> type() {
        return TYPE;
    }
}
