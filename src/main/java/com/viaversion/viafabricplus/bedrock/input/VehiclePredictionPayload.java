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
import net.raphimc.viabedrock.api.model.VehiclePrediction;

public record VehiclePredictionPayload(VehiclePrediction prediction) implements CustomPacketPayload {
    public static final Type<VehiclePredictionPayload> TYPE = new Type<>(Identifier.parse(VehiclePrediction.CHANNEL));
    public static final StreamCodec<RegistryFriendlyByteBuf, VehiclePredictionPayload> CODEC = CustomPacketPayload.codec(
        (payload, buffer) -> VehiclePrediction.TYPE.write(buffer, payload.prediction),
        buffer -> new VehiclePredictionPayload(VehiclePrediction.TYPE.read(buffer)));

    @Override
    public Type<VehiclePredictionPayload> type() {
        return TYPE;
    }
}
