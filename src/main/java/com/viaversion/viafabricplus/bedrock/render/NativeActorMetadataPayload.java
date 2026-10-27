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

public record NativeActorMetadataPayload(NativeActorMessage message) implements CustomPacketPayload {
    public static final Type<NativeActorMetadataPayload> TYPE = new Type<>(Identifier.parse(NativeActorMessage.METADATA_CHANNEL));
    public static final StreamCodec<RegistryFriendlyByteBuf, NativeActorMetadataPayload> CODEC = CustomPacketPayload.codec(
            (payload, buffer) -> NativeActorMessage.METADATA_TYPE.write(buffer, payload.message),
            buffer -> new NativeActorMetadataPayload(NativeActorMessage.METADATA_TYPE.read(buffer)));

    @Override
    public Type<NativeActorMetadataPayload> type() {
        return TYPE;
    }
}
