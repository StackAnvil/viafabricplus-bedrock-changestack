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

public record NativeSkinChangePayload(NativeSkinChange fragment) implements CustomPacketPayload {
    public static final Type<NativeSkinChangePayload> TYPE = new Type<>(Identifier.parse(NativeSkinChange.CHANNEL));
    public static final StreamCodec<RegistryFriendlyByteBuf, NativeSkinChangePayload> CODEC = CustomPacketPayload.codec(
            (payload, buffer) -> NativeSkinChange.TYPE.write(buffer, payload.fragment),
            buffer -> new NativeSkinChangePayload(NativeSkinChange.TYPE.read(buffer)));

    @Override
    public Type<NativeSkinChangePayload> type() { return TYPE; }
}
