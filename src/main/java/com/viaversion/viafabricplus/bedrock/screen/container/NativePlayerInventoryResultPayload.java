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
import net.raphimc.viabedrock.api.model.NativePlayerInventoryResult;

public record NativePlayerInventoryResultPayload(NativePlayerInventoryResult result) implements CustomPacketPayload {
    public static final Type<NativePlayerInventoryResultPayload> TYPE = new Type<>(Identifier.parse(NativePlayerInventoryResult.CHANNEL));
    public static final StreamCodec<RegistryFriendlyByteBuf, NativePlayerInventoryResultPayload> CODEC = CustomPacketPayload.codec(
            (payload, buffer) -> NativePlayerInventoryResult.TYPE.write(buffer, payload.result),
            buffer -> new NativePlayerInventoryResultPayload(NativePlayerInventoryResult.TYPE.read(buffer)));

    @Override
    public Type<NativePlayerInventoryResultPayload> type() { return TYPE; }
}
