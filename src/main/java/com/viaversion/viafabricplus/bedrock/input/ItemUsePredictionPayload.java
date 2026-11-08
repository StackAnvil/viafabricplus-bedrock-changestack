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
import net.raphimc.viabedrock.api.model.ItemUsePrediction;

public record ItemUsePredictionPayload(ItemUsePrediction prediction) implements CustomPacketPayload {
    public static final Type<ItemUsePredictionPayload> TYPE = new Type<>(Identifier.parse(ItemUsePrediction.CHANNEL));
    public static final StreamCodec<RegistryFriendlyByteBuf, ItemUsePredictionPayload> CODEC = CustomPacketPayload.codec(
        (payload, buffer) -> ItemUsePrediction.TYPE.write(buffer, payload.prediction),
        buffer -> new ItemUsePredictionPayload(ItemUsePrediction.TYPE.read(buffer)));

    @Override
    public Type<ItemUsePredictionPayload> type() {
        return TYPE;
    }
}
