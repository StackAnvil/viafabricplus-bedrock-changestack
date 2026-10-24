/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.movement.replay;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.raphimc.viabedrock.api.model.ActorSpatialCommand;

public record ActorSpatialPayload(ActorSpatialCommand message) implements CustomPacketPayload {
    public static final Type<ActorSpatialPayload> TYPE = new Type<>(Identifier.parse(ActorSpatialCommand.CHANNEL));
    public static final StreamCodec<RegistryFriendlyByteBuf, ActorSpatialPayload> CODEC = CustomPacketPayload.codec(
            (payload, buffer) -> ActorSpatialCommand.TYPE.write(buffer, payload.message),
            buffer -> new ActorSpatialPayload(ActorSpatialCommand.TYPE.read(buffer)));

    @Override
    public Type<ActorSpatialPayload> type() { return TYPE; }
}
