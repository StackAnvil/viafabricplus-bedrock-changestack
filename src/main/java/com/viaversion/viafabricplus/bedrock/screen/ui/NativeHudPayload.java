/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.screen.ui;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.raphimc.viabedrock.api.model.NativeHudMessage;

public record NativeHudPayload(NativeHudMessage message) implements CustomPacketPayload {
    public static final Type<NativeHudPayload> TYPE = new Type<>(Identifier.parse(NativeHudMessage.CHANNEL));
    public static final StreamCodec<RegistryFriendlyByteBuf, NativeHudPayload> CODEC = CustomPacketPayload.codec(
            (payload, buffer) -> NativeHudMessage.TYPE.write(buffer, payload.message),
            buffer -> new NativeHudPayload(NativeHudMessage.TYPE.read(buffer)));
    @Override public Type<NativeHudPayload> type() { return TYPE; }
}
