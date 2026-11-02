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
import net.raphimc.viabedrock.api.model.PlayerInventoryScreenReady;

public record PlayerInventoryScreenReadyPayload(PlayerInventoryScreenReady ready) implements CustomPacketPayload {
    public static final Type<PlayerInventoryScreenReadyPayload> TYPE = new Type<>(Identifier.parse(PlayerInventoryScreenReady.CHANNEL));
    public static final StreamCodec<RegistryFriendlyByteBuf, PlayerInventoryScreenReadyPayload> CODEC = CustomPacketPayload.codec(
            (payload, buffer) -> PlayerInventoryScreenReady.TYPE.write(buffer, payload.ready),
            buffer -> new PlayerInventoryScreenReadyPayload(PlayerInventoryScreenReady.TYPE.read(buffer)));

    @Override
    public Type<PlayerInventoryScreenReadyPayload> type() { return TYPE; }
}
