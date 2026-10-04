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
import net.raphimc.viabedrock.api.model.NativeParticlePlaybackMessage;

public record NativeParticlePlaybackPayload(NativeParticlePlaybackMessage message) implements CustomPacketPayload {
    public static final Type<NativeParticlePlaybackPayload> TYPE = new Type<>(Identifier.parse(NativeParticlePlaybackMessage.CHANNEL));
    public static final StreamCodec<RegistryFriendlyByteBuf, NativeParticlePlaybackPayload> CODEC = CustomPacketPayload.codec(
            (payload, buffer) -> NativeParticlePlaybackMessage.TYPE.write(buffer, payload.message),
            buffer -> new NativeParticlePlaybackPayload(NativeParticlePlaybackMessage.TYPE.read(buffer)));

    @Override
    public Type<NativeParticlePlaybackPayload> type() { return TYPE; }
}
