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
import net.raphimc.viabedrock.api.model.PlayerUpdateTiming;

public record PlayerUpdateTimingPayload(PlayerUpdateTiming timing) implements CustomPacketPayload {
    public static final Type<PlayerUpdateTimingPayload> TYPE = new Type<>(Identifier.parse(PlayerUpdateTiming.CHANNEL));
    public static final StreamCodec<RegistryFriendlyByteBuf, PlayerUpdateTimingPayload> CODEC = CustomPacketPayload.codec(
            (payload, buffer) -> PlayerUpdateTiming.TYPE.write(buffer, payload.timing),
            buffer -> new PlayerUpdateTimingPayload(PlayerUpdateTiming.TYPE.read(buffer)));

    @Override
    public Type<PlayerUpdateTimingPayload> type() {
        return TYPE;
    }
}
