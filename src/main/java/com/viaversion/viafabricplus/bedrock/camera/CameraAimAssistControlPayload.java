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
import net.raphimc.viabedrock.api.model.CameraAimAssistActivation;

public record CameraAimAssistControlPayload(CameraAimAssistActivation.Control control) implements CustomPacketPayload {
    public static final Type<CameraAimAssistControlPayload> TYPE = new Type<>(Identifier.parse(CameraAimAssistActivation.Control.CHANNEL));
    public static final StreamCodec<RegistryFriendlyByteBuf, CameraAimAssistControlPayload> CODEC = CustomPacketPayload.codec(
            (payload, buffer) -> CameraAimAssistActivation.Control.TYPE.write(buffer, payload.control),
            buffer -> new CameraAimAssistControlPayload(CameraAimAssistActivation.Control.TYPE.read(buffer)));

    @Override
    public Type<CameraAimAssistControlPayload> type() { return TYPE; }
}
