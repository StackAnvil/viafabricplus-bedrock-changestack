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
import net.raphimc.viabedrock.api.model.VehiclePredictionContext;

public record VehiclePredictionContextPayload(VehiclePredictionContext context) implements CustomPacketPayload {
    public static final Type<VehiclePredictionContextPayload> TYPE = new Type<>(Identifier.parse(VehiclePredictionContext.CHANNEL));
    public static final StreamCodec<RegistryFriendlyByteBuf, VehiclePredictionContextPayload> CODEC = CustomPacketPayload.codec(
        (payload, buffer) -> VehiclePredictionContext.TYPE.write(buffer, payload.context),
        buffer -> new VehiclePredictionContextPayload(VehiclePredictionContext.TYPE.read(buffer)));

    @Override
    public Type<VehiclePredictionContextPayload> type() {
        return TYPE;
    }
}
