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

public record NativeCustomEntitySamplerPayload(NativeCustomEntityMessage message) implements CustomPacketPayload {
    public static final Type<NativeCustomEntitySamplerPayload> TYPE = new Type<>(Identifier.parse(NativeCustomEntityMessage.SAMPLER_CHANNEL));
    public static final StreamCodec<RegistryFriendlyByteBuf, NativeCustomEntitySamplerPayload> CODEC = CustomPacketPayload.codec(
            (payload, buffer) -> NativeCustomEntityMessage.SAMPLER_TYPE.write(buffer, payload.message),
            buffer -> new NativeCustomEntitySamplerPayload(NativeCustomEntityMessage.SAMPLER_TYPE.read(buffer)));

    @Override
    public Type<NativeCustomEntitySamplerPayload> type() {
        return TYPE;
    }
}
