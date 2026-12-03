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
import net.raphimc.viabedrock.api.model.PlayerAttributeTiming;

public record PlayerAttributeTimingPayload(PlayerAttributeTiming timing) implements CustomPacketPayload {
    public static final Type<PlayerAttributeTimingPayload> TYPE = new Type<>(Identifier.parse(PlayerAttributeTiming.CHANNEL));
    public static final StreamCodec<RegistryFriendlyByteBuf, PlayerAttributeTimingPayload> CODEC = CustomPacketPayload.codec(
            (payload, buffer) -> PlayerAttributeTiming.TYPE.write(buffer, payload.timing),
            buffer -> new PlayerAttributeTimingPayload(PlayerAttributeTiming.TYPE.read(buffer)));

    @Override
    public Type<PlayerAttributeTimingPayload> type() {
        return TYPE;
    }
}
