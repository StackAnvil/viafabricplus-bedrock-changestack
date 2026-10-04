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
import net.raphimc.viabedrock.api.model.NativeBlockIdentifiers;

public record NativeBlockIdentifiersPayload(NativeBlockIdentifiers message) implements CustomPacketPayload {
    public static final Type<NativeBlockIdentifiersPayload> TYPE = new Type<>(Identifier.parse(NativeBlockIdentifiers.CHANNEL));
    public static final StreamCodec<RegistryFriendlyByteBuf, NativeBlockIdentifiersPayload> CODEC = CustomPacketPayload.codec(
            (payload, buffer) -> NativeBlockIdentifiers.TYPE.write(buffer, payload.message),
            buffer -> new NativeBlockIdentifiersPayload(NativeBlockIdentifiers.TYPE.read(buffer)));

    @Override
    public Type<NativeBlockIdentifiersPayload> type() { return TYPE; }
}
