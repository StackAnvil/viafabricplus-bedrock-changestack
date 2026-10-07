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
import net.raphimc.viabedrock.api.model.NativeContainerMessage;

public record NativeContainerPayload(NativeContainerMessage message) implements CustomPacketPayload {
    public static final Type<NativeContainerPayload> TYPE = new Type<>(Identifier.parse(NativeContainerMessage.CHANNEL));
    public static final StreamCodec<RegistryFriendlyByteBuf, NativeContainerPayload> CODEC = CustomPacketPayload.codec(
        (payload, buffer) -> NativeContainerMessage.TYPE.write(buffer, payload.message),
        buffer -> new NativeContainerPayload(NativeContainerMessage.TYPE.read(buffer)));

    @Override
    public Type<NativeContainerPayload> type() { return TYPE; }
}
