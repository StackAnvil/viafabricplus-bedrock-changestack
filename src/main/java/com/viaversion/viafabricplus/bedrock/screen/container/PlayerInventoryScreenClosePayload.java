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
import net.raphimc.viabedrock.api.model.PlayerInventoryScreenClose;

public record PlayerInventoryScreenClosePayload(PlayerInventoryScreenClose close) implements CustomPacketPayload {
    public static final Type<PlayerInventoryScreenClosePayload> TYPE = new Type<>(Identifier.parse(PlayerInventoryScreenClose.CHANNEL));
    public static final StreamCodec<RegistryFriendlyByteBuf, PlayerInventoryScreenClosePayload> CODEC = CustomPacketPayload.codec(
            (payload, buffer) -> PlayerInventoryScreenClose.TYPE.write(buffer, payload.close),
            buffer -> new PlayerInventoryScreenClosePayload(PlayerInventoryScreenClose.TYPE.read(buffer)));

    @Override
    public Type<PlayerInventoryScreenClosePayload> type() { return TYPE; }
}
