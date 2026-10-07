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
import net.raphimc.viabedrock.api.model.NativeProjectileOwnerMessage;

public record NativeProjectileOwnerPayload(NativeProjectileOwnerMessage message) implements CustomPacketPayload {
    public static final Type<NativeProjectileOwnerPayload> TYPE = new Type<>(Identifier.parse(NativeProjectileOwnerMessage.CHANNEL));
    public static final StreamCodec<RegistryFriendlyByteBuf, NativeProjectileOwnerPayload> CODEC = CustomPacketPayload.codec(
            (payload, buffer) -> NativeProjectileOwnerMessage.TYPE.write(buffer, payload.message),
            buffer -> new NativeProjectileOwnerPayload(NativeProjectileOwnerMessage.TYPE.read(buffer)));

    @Override
    public Type<NativeProjectileOwnerPayload> type() {
        return TYPE;
    }
}
