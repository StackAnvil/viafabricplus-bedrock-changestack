/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.screen.container;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.raphimc.viabedrock.api.model.PlayerInventoryScreenRequest;

public record PlayerInventoryScreenRequestPayload(PlayerInventoryScreenRequest request) implements CustomPacketPayload {
    public static final Type<PlayerInventoryScreenRequestPayload> TYPE = new Type<>(Identifier.parse(PlayerInventoryScreenRequest.CHANNEL));
    public static final StreamCodec<RegistryFriendlyByteBuf, PlayerInventoryScreenRequestPayload> CODEC = CustomPacketPayload.codec(
            (payload, buffer) -> PlayerInventoryScreenRequest.TYPE.write(buffer, payload.request),
            buffer -> new PlayerInventoryScreenRequestPayload(PlayerInventoryScreenRequest.TYPE.read(buffer)));

    @Override
    public Type<PlayerInventoryScreenRequestPayload> type() { return TYPE; }
}
