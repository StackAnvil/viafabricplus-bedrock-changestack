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
import net.raphimc.viabedrock.api.model.NativePlayerInventoryAction;

public record NativePlayerInventoryActionPayload(NativePlayerInventoryAction action) implements CustomPacketPayload {
    public static final Type<NativePlayerInventoryActionPayload> TYPE = new Type<>(Identifier.parse(NativePlayerInventoryAction.CHANNEL));
    public static final StreamCodec<RegistryFriendlyByteBuf, NativePlayerInventoryActionPayload> CODEC = CustomPacketPayload.codec(
            (payload, buffer) -> NativePlayerInventoryAction.TYPE.write(buffer, payload.action),
            buffer -> new NativePlayerInventoryActionPayload(NativePlayerInventoryAction.TYPE.read(buffer)));

    @Override
    public Type<NativePlayerInventoryActionPayload> type() { return TYPE; }
}
