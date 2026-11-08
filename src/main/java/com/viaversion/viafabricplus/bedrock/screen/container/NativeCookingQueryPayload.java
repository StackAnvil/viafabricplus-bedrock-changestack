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
import net.raphimc.viabedrock.api.model.NativeCookingQuery;

public record NativeCookingQueryPayload(NativeCookingQuery query) implements CustomPacketPayload {
    public static final Type<NativeCookingQueryPayload> TYPE = new Type<>(Identifier.parse(NativeCookingQuery.CHANNEL));
    public static final StreamCodec<RegistryFriendlyByteBuf, NativeCookingQueryPayload> CODEC = CustomPacketPayload.codec(
            (payload, buffer) -> NativeCookingQuery.TYPE.write(buffer, payload.query),
            buffer -> new NativeCookingQueryPayload(NativeCookingQuery.TYPE.read(buffer)));

    @Override
    public Type<NativeCookingQueryPayload> type() { return TYPE; }
}
