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
import net.raphimc.viabedrock.api.model.NativePlayerInventoryMessage;

public record NativePlayerInventoryPayload(NativePlayerInventoryMessage message) implements CustomPacketPayload {
    public static final Type<NativePlayerInventoryPayload> TYPE = new Type<>(Identifier.parse(NativePlayerInventoryMessage.CHANNEL));
    public static final StreamCodec<RegistryFriendlyByteBuf, NativePlayerInventoryPayload> CODEC = CustomPacketPayload.codec(
            (payload, buffer) -> NativePlayerInventoryMessage.TYPE.write(buffer, payload.message),
            buffer -> new NativePlayerInventoryPayload(NativePlayerInventoryMessage.TYPE.read(buffer)));

    @Override
    public Type<NativePlayerInventoryPayload> type() { return TYPE; }
}
