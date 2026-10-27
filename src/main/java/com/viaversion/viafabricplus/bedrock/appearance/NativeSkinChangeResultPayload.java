/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.appearance;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.raphimc.viabedrock.api.model.NativeSkinChange;

public record NativeSkinChangeResultPayload(NativeSkinChange.Result result) implements CustomPacketPayload {
    public static final Type<NativeSkinChangeResultPayload> TYPE = new Type<>(Identifier.parse(NativeSkinChange.Result.CHANNEL));
    public static final StreamCodec<RegistryFriendlyByteBuf, NativeSkinChangeResultPayload> CODEC = CustomPacketPayload.codec(
            (payload, buffer) -> NativeSkinChange.Result.TYPE.write(buffer, payload.result),
            buffer -> new NativeSkinChangeResultPayload(NativeSkinChange.Result.TYPE.read(buffer)));

    @Override
    public Type<NativeSkinChangeResultPayload> type() { return TYPE; }
}
