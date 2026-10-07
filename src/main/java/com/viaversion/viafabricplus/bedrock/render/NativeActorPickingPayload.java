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
import net.raphimc.viabedrock.api.model.NativeActorPickingMessage;

public record NativeActorPickingPayload(NativeActorPickingMessage message) implements CustomPacketPayload {
    public static final Type<NativeActorPickingPayload> TYPE = new Type<>(Identifier.parse(NativeActorPickingMessage.CHANNEL));
    public static final StreamCodec<RegistryFriendlyByteBuf, NativeActorPickingPayload> CODEC = CustomPacketPayload.codec(
            (payload, buffer) -> NativeActorPickingMessage.TYPE.write(buffer, payload.message),
            buffer -> new NativeActorPickingPayload(NativeActorPickingMessage.TYPE.read(buffer)));

    @Override
    public Type<NativeActorPickingPayload> type() {
        return TYPE;
    }
}
