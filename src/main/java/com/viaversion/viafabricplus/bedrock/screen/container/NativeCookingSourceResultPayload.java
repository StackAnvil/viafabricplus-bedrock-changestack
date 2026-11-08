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
import net.raphimc.viabedrock.api.model.NativeCookingSourceResult;

public record NativeCookingSourceResultPayload(NativeCookingSourceResult result) implements CustomPacketPayload {
    public static final Type<NativeCookingSourceResultPayload> TYPE = new Type<>(Identifier.parse(NativeCookingSourceResult.CHANNEL));
    public static final StreamCodec<RegistryFriendlyByteBuf, NativeCookingSourceResultPayload> CODEC = CustomPacketPayload.codec(
            (payload, buffer) -> NativeCookingSourceResult.TYPE.write(buffer, payload.result),
            buffer -> new NativeCookingSourceResultPayload(NativeCookingSourceResult.TYPE.read(buffer)));

    @Override
    public Type<NativeCookingSourceResultPayload> type() { return TYPE; }
}
