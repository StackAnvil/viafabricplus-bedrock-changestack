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
import net.raphimc.viabedrock.api.model.CameraAimAssistMessage;

public record CameraAimAssistPayload(CameraAimAssistMessage message) implements CustomPacketPayload {
    public static final Type<CameraAimAssistPayload> TYPE = new Type<>(Identifier.parse(CameraAimAssistMessage.CHANNEL));
    public static final StreamCodec<RegistryFriendlyByteBuf, CameraAimAssistPayload> CODEC = CustomPacketPayload.codec(
            (payload, buffer) -> CameraAimAssistMessage.TYPE.write(buffer, payload.message),
            buffer -> new CameraAimAssistPayload(CameraAimAssistMessage.TYPE.read(buffer)));

    @Override
    public Type<CameraAimAssistPayload> type() { return TYPE; }
}
