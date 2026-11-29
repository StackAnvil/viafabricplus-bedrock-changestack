/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.block;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.raphimc.viabedrock.api.model.CauldronLiquidMessage;

public record CauldronLiquidPayload(CauldronLiquidMessage message) implements CustomPacketPayload {
    public static final Type<CauldronLiquidPayload> TYPE = new Type<>(Identifier.parse(CauldronLiquidMessage.CHANNEL));
    public static final StreamCodec<RegistryFriendlyByteBuf, CauldronLiquidPayload> CODEC = CustomPacketPayload.codec(
        (payload, buffer) -> CauldronLiquidMessage.TYPE.write(buffer, payload.message),
        buffer -> new CauldronLiquidPayload(CauldronLiquidMessage.TYPE.read(buffer)));

    @Override
    public Type<CauldronLiquidPayload> type() {
        return TYPE;
    }
}
