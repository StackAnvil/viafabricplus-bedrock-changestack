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
import net.raphimc.viabedrock.api.model.NativeCookingMessage;

public record NativeCookingPayload(NativeCookingMessage message) implements CustomPacketPayload {
    public static final Type<NativeCookingPayload> TYPE = new Type<>(Identifier.parse(NativeCookingMessage.CHANNEL));
    public static final StreamCodec<RegistryFriendlyByteBuf, NativeCookingPayload> CODEC = CustomPacketPayload.codec(
            (payload, buffer) -> NativeCookingMessage.TYPE.write(buffer, payload.message),
            buffer -> new NativeCookingPayload(NativeCookingMessage.TYPE.read(buffer)));

    @Override
    public Type<NativeCookingPayload> type() { return TYPE; }
}

