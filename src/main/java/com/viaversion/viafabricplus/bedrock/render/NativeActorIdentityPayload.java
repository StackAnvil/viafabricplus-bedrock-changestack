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

public record NativeActorIdentityPayload(NativeActorMessage message) implements CustomPacketPayload {
    public static final Type<NativeActorIdentityPayload> TYPE = new Type<>(Identifier.parse(NativeActorMessage.CURRENT_CHANNEL));
    public static final StreamCodec<RegistryFriendlyByteBuf, NativeActorIdentityPayload> CODEC = CustomPacketPayload.codec(
            (payload, buffer) -> NativeActorMessage.CURRENT_TYPE.write(buffer, payload.message),
            buffer -> new NativeActorIdentityPayload(NativeActorMessage.CURRENT_TYPE.read(buffer)));

    @Override
    public Type<NativeActorIdentityPayload> type() {
        return TYPE;
    }
}
