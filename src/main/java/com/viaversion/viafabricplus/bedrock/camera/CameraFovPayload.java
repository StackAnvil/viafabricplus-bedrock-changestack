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
import net.raphimc.viabedrock.api.model.CameraFovState;

public record CameraFovPayload(CameraFovState state) implements CustomPacketPayload {
    public static final Type<CameraFovPayload> TYPE = new Type<>(Identifier.parse(CameraFovState.CHANNEL));
    public static final StreamCodec<RegistryFriendlyByteBuf, CameraFovPayload> CODEC = CustomPacketPayload.codec(
            (payload, buffer) -> CameraFovState.TYPE.write(buffer, payload.state),
            buffer -> new CameraFovPayload(CameraFovState.TYPE.read(buffer)));

    @Override
    public Type<CameraFovPayload> type() { return TYPE; }
}
