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
import net.raphimc.viabedrock.api.model.RemotePlayerMovement;

public record RemotePlayerMovementPayload(RemotePlayerMovement movement) implements CustomPacketPayload {
    public static final Type<RemotePlayerMovementPayload> TYPE = new Type<>(Identifier.parse(RemotePlayerMovement.CHANNEL));
    public static final StreamCodec<RegistryFriendlyByteBuf, RemotePlayerMovementPayload> CODEC = CustomPacketPayload.codec(
            (payload, buffer) -> RemotePlayerMovement.TYPE.write(buffer, payload.movement),
            buffer -> new RemotePlayerMovementPayload(RemotePlayerMovement.TYPE.read(buffer)));

    @Override
    public Type<RemotePlayerMovementPayload> type() { return TYPE; }
}
