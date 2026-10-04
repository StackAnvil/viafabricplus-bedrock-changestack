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
import net.raphimc.viabedrock.api.model.SoundPlaybackMessage;

public record SoundPlaybackPayload(SoundPlaybackMessage message) implements CustomPacketPayload {
    public static final Type<SoundPlaybackPayload> TYPE = new Type<>(Identifier.parse(SoundPlaybackMessage.CHANNEL));
    public static final StreamCodec<RegistryFriendlyByteBuf, SoundPlaybackPayload> CODEC = CustomPacketPayload.codec(
            (payload, buffer) -> SoundPlaybackMessage.TYPE.write(buffer, payload.message),
            buffer -> new SoundPlaybackPayload(SoundPlaybackMessage.TYPE.read(buffer)));

    @Override
    public Type<SoundPlaybackPayload> type() { return TYPE; }
}
