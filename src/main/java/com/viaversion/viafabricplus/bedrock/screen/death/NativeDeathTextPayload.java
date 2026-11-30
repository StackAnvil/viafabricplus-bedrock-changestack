/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.screen.death;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.raphimc.viabedrock.api.model.NativeDeathText;

/** The translated death reason before ViaBedrock converts it to a Java component. */
public record NativeDeathTextPayload(NativeDeathText text) implements CustomPacketPayload {
    public static final Type<NativeDeathTextPayload> TYPE = new Type<>(Identifier.parse(NativeDeathText.CHANNEL));
    public static final StreamCodec<RegistryFriendlyByteBuf, NativeDeathTextPayload> CODEC = CustomPacketPayload.codec(
            (payload, buffer) -> NativeDeathText.TYPE.write(buffer, payload.text),
            buffer -> new NativeDeathTextPayload(NativeDeathText.TYPE.read(buffer)));

    @Override
    public Type<NativeDeathTextPayload> type() {
        return TYPE;
    }
}
