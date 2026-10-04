/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.render;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.raphimc.viabedrock.api.model.NativeCustomEntityMessage;

public record NativeCustomEntityPayload(NativeCustomEntityMessage message) implements CustomPacketPayload {
    public static final Type<NativeCustomEntityPayload> TYPE = new Type<>(Identifier.parse(NativeCustomEntityMessage.CHANNEL));
    public static final StreamCodec<RegistryFriendlyByteBuf, NativeCustomEntityPayload> CODEC = CustomPacketPayload.codec(
            (payload, buffer) -> NativeCustomEntityMessage.TYPE.write(buffer, payload.message),
            buffer -> new NativeCustomEntityPayload(NativeCustomEntityMessage.TYPE.read(buffer)));

    @Override
    public Type<NativeCustomEntityPayload> type() {
        return TYPE;
    }
}
