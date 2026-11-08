/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.screen.container;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.raphimc.viabedrock.api.model.NativeCookingQueryResult;

public record NativeCookingQueryResultPayload(NativeCookingQueryResult result) implements CustomPacketPayload {
    public static final Type<NativeCookingQueryResultPayload> TYPE = new Type<>(Identifier.parse(NativeCookingQueryResult.CHANNEL));
    public static final StreamCodec<RegistryFriendlyByteBuf, NativeCookingQueryResultPayload> CODEC = CustomPacketPayload.codec(
            (payload, buffer) -> NativeCookingQueryResult.TYPE.write(buffer, payload.result),
            buffer -> new NativeCookingQueryResultPayload(NativeCookingQueryResult.TYPE.read(buffer)));

    @Override
    public Type<NativeCookingQueryResultPayload> type() { return TYPE; }
}
