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
import net.raphimc.viabedrock.api.model.PlayerInput;

public record RawInputPayload(PlayerInput input) implements CustomPacketPayload {
    public static final Type<RawInputPayload> TYPE = new Type<>(Identifier.parse(PlayerInput.CHANNEL));
    public static final StreamCodec<RegistryFriendlyByteBuf, RawInputPayload> CODEC = CustomPacketPayload.codec(
        (payload, buffer) -> PlayerInput.TYPE.write(buffer, payload.input),
        buffer -> new RawInputPayload(PlayerInput.TYPE.read(buffer)));

    @Override
    public Type<RawInputPayload> type() {
        return TYPE;
    }
}
