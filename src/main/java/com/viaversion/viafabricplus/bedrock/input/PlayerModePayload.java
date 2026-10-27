/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.input;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.raphimc.viabedrock.api.model.PlayerModeMessage;

public record PlayerModePayload(PlayerModeMessage message) implements CustomPacketPayload {
    public static final Type<PlayerModePayload> TYPE = new Type<>(Identifier.parse(PlayerModeMessage.CHANNEL));
    public static final StreamCodec<RegistryFriendlyByteBuf, PlayerModePayload> CODEC = CustomPacketPayload.codec(
            (payload, buffer) -> PlayerModeMessage.TYPE.write(buffer, payload.message),
            buffer -> new PlayerModePayload(PlayerModeMessage.TYPE.read(buffer)));

    @Override
    public Type<PlayerModePayload> type() { return TYPE; }
}
