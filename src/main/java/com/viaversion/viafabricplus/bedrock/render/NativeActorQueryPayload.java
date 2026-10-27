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
import net.raphimc.viabedrock.api.model.NativeActorMessage;

public record NativeActorQueryPayload(NativeActorMessage message) implements CustomPacketPayload {
    public static final Type<NativeActorQueryPayload> TYPE = new Type<>(Identifier.parse(NativeActorMessage.QUERY_CHANNEL));
    public static final StreamCodec<RegistryFriendlyByteBuf, NativeActorQueryPayload> CODEC = CustomPacketPayload.codec(
            (payload, buffer) -> NativeActorMessage.QUERY_TYPE.write(buffer, payload.message),
            buffer -> new NativeActorQueryPayload(NativeActorMessage.QUERY_TYPE.read(buffer)));

    @Override
    public Type<NativeActorQueryPayload> type() {
        return TYPE;
    }
}
