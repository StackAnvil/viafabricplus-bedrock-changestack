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
import net.raphimc.viabedrock.api.model.CameraFollowState;

public record CameraFollowPayload(CameraFollowState state) implements CustomPacketPayload {
    public static final Type<CameraFollowPayload> TYPE = new Type<>(Identifier.parse(CameraFollowState.CHANNEL));
    public static final StreamCodec<RegistryFriendlyByteBuf, CameraFollowPayload> CODEC = CustomPacketPayload.codec(
            (payload, buffer) -> CameraFollowState.TYPE.write(buffer, payload.state),
            buffer -> new CameraFollowPayload(CameraFollowState.TYPE.read(buffer)));

    @Override
    public Type<CameraFollowPayload> type() { return TYPE; }
}
