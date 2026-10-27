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
import net.raphimc.viabedrock.api.model.EmoteAction;

public record NativeEmotePolicyPayload(EmoteAction.Policy policy) implements CustomPacketPayload {
    public static final Type<NativeEmotePolicyPayload> TYPE = new Type<>(Identifier.parse(EmoteAction.Policy.CHANNEL));
    public static final StreamCodec<RegistryFriendlyByteBuf, NativeEmotePolicyPayload> CODEC = CustomPacketPayload.codec(
            (payload, buffer) -> EmoteAction.Policy.TYPE.write(buffer, payload.policy),
            buffer -> new NativeEmotePolicyPayload(EmoteAction.Policy.TYPE.read(buffer)));

    @Override
    public Type<NativeEmotePolicyPayload> type() { return TYPE; }
}
