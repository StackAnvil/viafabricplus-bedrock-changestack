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
import net.raphimc.viabedrock.api.model.PlayerCorrection;

public record PlayerCorrectionPayload(PlayerCorrection correction) implements CustomPacketPayload {
    public static final Type<PlayerCorrectionPayload> TYPE = new Type<>(Identifier.parse(PlayerCorrection.CHANNEL));
    public static final StreamCodec<RegistryFriendlyByteBuf, PlayerCorrectionPayload> CODEC = CustomPacketPayload.codec(
        (payload, buffer) -> PlayerCorrection.TYPE.write(buffer, payload.correction),
        buffer -> new PlayerCorrectionPayload(PlayerCorrection.TYPE.read(buffer)));

    @Override
    public Type<PlayerCorrectionPayload> type() {
        return TYPE;
    }
}
