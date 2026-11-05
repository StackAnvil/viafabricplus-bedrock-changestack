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
import net.raphimc.viabedrock.api.model.NativeBundleResult;

public record NativeBundleResultPayload(NativeBundleResult result) implements CustomPacketPayload {
    public static final Type<NativeBundleResultPayload> TYPE = new Type<>(Identifier.parse(NativeBundleResult.CHANNEL));
    public static final StreamCodec<RegistryFriendlyByteBuf, NativeBundleResultPayload> CODEC = CustomPacketPayload.codec(
            (payload, buffer) -> NativeBundleResult.TYPE.write(buffer, payload.result),
            buffer -> new NativeBundleResultPayload(NativeBundleResult.TYPE.read(buffer)));

    @Override
    public Type<NativeBundleResultPayload> type() { return TYPE; }
}
