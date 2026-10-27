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

/** The same negotiated local controls apply to direct Bedrock and ViaProxy connections. */
public record NativeEmoteActionPayload(EmoteAction action) implements CustomPacketPayload {
    public static final Type<NativeEmoteActionPayload> TYPE = new Type<>(Identifier.parse(EmoteAction.CHANNEL));
    public static final StreamCodec<RegistryFriendlyByteBuf, NativeEmoteActionPayload> CODEC = CustomPacketPayload.codec(
            (payload, buffer) -> EmoteAction.TYPE.write(buffer, payload.action),
            buffer -> new NativeEmoteActionPayload(EmoteAction.TYPE.read(buffer)));

    @Override
    public Type<NativeEmoteActionPayload> type() { return TYPE; }
}
