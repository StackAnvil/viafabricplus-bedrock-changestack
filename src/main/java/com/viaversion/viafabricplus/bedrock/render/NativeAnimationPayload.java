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
import net.raphimc.viabedrock.api.model.NativeAnimationMessage;

public record NativeAnimationPayload(NativeAnimationMessage message) implements CustomPacketPayload {
    public static final Type<NativeAnimationPayload> TYPE = new Type<>(Identifier.parse(NativeAnimationMessage.CHANNEL));
    public static final StreamCodec<RegistryFriendlyByteBuf, NativeAnimationPayload> CODEC = CustomPacketPayload.codec(
            (payload, buffer) -> NativeAnimationMessage.TYPE.write(buffer, payload.message),
            buffer -> new NativeAnimationPayload(NativeAnimationMessage.TYPE.read(buffer)));

    @Override
    public Type<NativeAnimationPayload> type() {
        return TYPE;
    }
}
