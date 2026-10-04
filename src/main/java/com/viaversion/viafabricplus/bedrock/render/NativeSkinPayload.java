/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.render;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.raphimc.viabedrock.api.model.NativeSkinFragment;

public record NativeSkinPayload(NativeSkinFragment fragment) implements CustomPacketPayload {
    public static final Type<NativeSkinPayload> TYPE = new Type<>(Identifier.parse(NativeSkinFragment.CHANNEL));
    public static final StreamCodec<RegistryFriendlyByteBuf, NativeSkinPayload> CODEC = CustomPacketPayload.codec(
            (payload, buffer) -> NativeSkinFragment.TYPE.write(buffer, payload.fragment),
            buffer -> new NativeSkinPayload(NativeSkinFragment.TYPE.read(buffer)));

    @Override
    public Type<NativeSkinPayload> type() { return TYPE; }
}
