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
import net.raphimc.viabedrock.api.model.NativeFurnaceOptions;
import net.raphimc.viabedrock.protocol.model.FurnaceOptions;

public record NativeFurnaceOptionsPayload(FurnaceOptions options) implements CustomPacketPayload {
    public static final Type<NativeFurnaceOptionsPayload> TYPE =
            new Type<>(Identifier.parse(NativeFurnaceOptions.CHANNEL));
    public static final StreamCodec<RegistryFriendlyByteBuf, NativeFurnaceOptionsPayload> CODEC =
            CustomPacketPayload.codec(
                    (payload, buffer) -> NativeFurnaceOptions.TYPE.write(buffer, payload.options),
                    buffer -> new NativeFurnaceOptionsPayload(NativeFurnaceOptions.TYPE.read(buffer)));

    @Override
    public Type<NativeFurnaceOptionsPayload> type() {
        return TYPE;
    }
}
