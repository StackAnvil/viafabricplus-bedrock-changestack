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

public record NativeActorDataPayload(NativeActorMessage message) implements CustomPacketPayload {
    public static final Type<NativeActorDataPayload> TYPE = new Type<>(Identifier.parse(NativeActorMessage.DATA_CHANNEL));
    public static final StreamCodec<RegistryFriendlyByteBuf, NativeActorDataPayload> CODEC = CustomPacketPayload.codec(
            (payload, buffer) -> NativeActorMessage.DATA_TYPE.write(buffer, payload.message),
            buffer -> new NativeActorDataPayload(NativeActorMessage.DATA_TYPE.read(buffer)));

    @Override
    public Type<NativeActorDataPayload> type() {
        return TYPE;
    }
}
