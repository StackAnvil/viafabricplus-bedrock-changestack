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

public record NativeActorColorPayload(NativeActorMessage message) implements CustomPacketPayload {
    public static final Type<NativeActorColorPayload> TYPE = new Type<>(Identifier.parse(NativeActorMessage.COLOR_CHANNEL));
    public static final StreamCodec<RegistryFriendlyByteBuf, NativeActorColorPayload> CODEC = CustomPacketPayload.codec(
            (payload, buffer) -> NativeActorMessage.COLOR_TYPE.write(buffer, payload.message),
            buffer -> new NativeActorColorPayload(NativeActorMessage.COLOR_TYPE.read(buffer)));

    @Override
    public Type<NativeActorColorPayload> type() {
        return TYPE;
    }
}
