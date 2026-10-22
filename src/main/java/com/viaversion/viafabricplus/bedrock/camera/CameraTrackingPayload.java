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
import net.raphimc.viabedrock.api.model.CameraTrackingState;

public record CameraTrackingPayload(CameraTrackingState state) implements CustomPacketPayload {
    public static final Type<CameraTrackingPayload> TYPE = new Type<>(Identifier.parse(CameraTrackingState.CHANNEL));
    public static final StreamCodec<RegistryFriendlyByteBuf, CameraTrackingPayload> CODEC = CustomPacketPayload.codec(
            (payload, buffer) -> CameraTrackingState.TYPE.write(buffer, payload.state),
            buffer -> new CameraTrackingPayload(CameraTrackingState.TYPE.read(buffer)));

    @Override
    public Type<CameraTrackingPayload> type() { return TYPE; }
}
