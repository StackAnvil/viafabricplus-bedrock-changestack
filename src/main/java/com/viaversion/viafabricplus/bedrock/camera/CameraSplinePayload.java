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
import net.raphimc.viabedrock.api.model.CameraSplineState;

public record CameraSplinePayload(CameraSplineState state) implements CustomPacketPayload {
    public static final Type<CameraSplinePayload> TYPE = new Type<>(Identifier.parse(CameraSplineState.CHANNEL));
    public static final StreamCodec<RegistryFriendlyByteBuf, CameraSplinePayload> CODEC = CustomPacketPayload.codec(
            (payload, buffer) -> CameraSplineState.TYPE.write(buffer, payload.state),
            buffer -> new CameraSplinePayload(CameraSplineState.TYPE.read(buffer)));

    @Override
    public Type<CameraSplinePayload> type() { return TYPE; }
}
