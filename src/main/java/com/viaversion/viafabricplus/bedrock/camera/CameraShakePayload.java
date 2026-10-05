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
import net.raphimc.viabedrock.api.model.CameraShakeState;

public record CameraShakePayload(CameraShakeState state) implements CustomPacketPayload {
    public static final Type<CameraShakePayload> TYPE =
            new Type<>(Identifier.parse(CameraShakeState.CHANNEL));
    public static final StreamCodec<RegistryFriendlyByteBuf, CameraShakePayload> CODEC =
            CustomPacketPayload.codec(
                    (payload, buffer) -> CameraShakeState.TYPE.write(buffer, payload.state),
                    buffer -> new CameraShakePayload(CameraShakeState.TYPE.read(buffer)));

    @Override
    public Type<CameraShakePayload> type() {
        return TYPE;
    }
}
