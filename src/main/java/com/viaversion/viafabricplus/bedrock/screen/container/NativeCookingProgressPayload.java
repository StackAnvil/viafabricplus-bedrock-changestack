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
import net.raphimc.viabedrock.api.model.NativeCookingProgress;

public record NativeCookingProgressPayload(NativeCookingProgress progress) implements CustomPacketPayload {
    public static final Type<NativeCookingProgressPayload> TYPE = new Type<>(Identifier.parse(NativeCookingProgress.CHANNEL));
    public static final StreamCodec<RegistryFriendlyByteBuf, NativeCookingProgressPayload> CODEC = CustomPacketPayload.codec(
            (payload, buffer) -> NativeCookingProgress.TYPE.write(buffer, payload.progress),
            buffer -> new NativeCookingProgressPayload(NativeCookingProgress.TYPE.read(buffer)));

    @Override
    public Type<NativeCookingProgressPayload> type() { return TYPE; }
}

