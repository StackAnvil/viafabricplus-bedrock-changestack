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
import net.raphimc.viabedrock.api.model.FlightMovementContext;

public record FlightMovementPayload(FlightMovementContext context) implements CustomPacketPayload {
    public static final Type<FlightMovementPayload> TYPE = new Type<>(Identifier.parse(FlightMovementContext.CHANNEL));
    public static final StreamCodec<RegistryFriendlyByteBuf, FlightMovementPayload> CODEC = CustomPacketPayload.codec(
            (payload, buffer) -> FlightMovementContext.TYPE.write(buffer, payload.context),
            buffer -> new FlightMovementPayload(FlightMovementContext.TYPE.read(buffer)));

    @Override
    public Type<FlightMovementPayload> type() {
        return TYPE;
    }
}
