/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.appearance;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.raphimc.viabedrock.api.model.MapDecorationsMessage;

public record MapDecorationsPayload(MapDecorationsMessage message) implements CustomPacketPayload {
    public static final Type<MapDecorationsPayload> TYPE = new Type<>(Identifier.parse(MapDecorationsMessage.CHANNEL));
    public static final StreamCodec<RegistryFriendlyByteBuf, MapDecorationsPayload> CODEC = CustomPacketPayload.codec(
        (payload, buffer) -> MapDecorationsMessage.TYPE.write(buffer, payload.message),
        buffer -> new MapDecorationsPayload(MapDecorationsMessage.TYPE.read(buffer)));

    @Override
    public Type<MapDecorationsPayload> type() {
        return TYPE;
    }
}
