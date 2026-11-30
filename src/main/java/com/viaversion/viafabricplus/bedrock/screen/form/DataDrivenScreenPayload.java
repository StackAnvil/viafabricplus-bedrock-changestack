/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.screen.form;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.raphimc.viabedrock.api.model.DataDrivenScreenMessage;

public record DataDrivenScreenPayload(DataDrivenScreenMessage message) implements CustomPacketPayload {
    public static final Type<DataDrivenScreenPayload> TYPE = new Type<>(Identifier.parse(DataDrivenScreenMessage.CHANNEL));
    public static final StreamCodec<RegistryFriendlyByteBuf, DataDrivenScreenPayload> CODEC = CustomPacketPayload.codec(
        (payload, buffer) -> DataDrivenScreenMessage.TYPE.write(buffer, payload.message),
        buffer -> new DataDrivenScreenPayload(DataDrivenScreenMessage.TYPE.read(buffer)));

    @Override
    public Type<DataDrivenScreenPayload> type() {
        return TYPE;
    }
}
