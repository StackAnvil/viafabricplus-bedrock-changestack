/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.camera;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.raphimc.viabedrock.api.model.CameraPositionState;

public record CameraPositionPayload(CameraPositionState state) implements CustomPacketPayload {
    public static final Type<CameraPositionPayload> TYPE = new Type<>(Identifier.parse(CameraPositionState.CHANNEL));
    public static final StreamCodec<RegistryFriendlyByteBuf, CameraPositionPayload> CODEC = CustomPacketPayload.codec(
            (payload, buffer) -> CameraPositionState.TYPE.write(buffer, payload.state),
            buffer -> new CameraPositionPayload(CameraPositionState.TYPE.read(buffer)));

    @Override
    public Type<CameraPositionPayload> type() { return TYPE; }
}
