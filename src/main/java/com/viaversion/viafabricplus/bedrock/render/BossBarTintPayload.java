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
import net.raphimc.viabedrock.api.model.NativeBossBarTints;

public record BossBarTintPayload(NativeBossBarTints tints) implements CustomPacketPayload {
    public static final Type<BossBarTintPayload> TYPE = new Type<>(Identifier.parse(NativeBossBarTints.CHANNEL));
    public static final StreamCodec<RegistryFriendlyByteBuf, BossBarTintPayload> CODEC = CustomPacketPayload.codec(
            (payload, buffer) -> NativeBossBarTints.TYPE.write(buffer, payload.tints),
            buffer -> new BossBarTintPayload(NativeBossBarTints.TYPE.read(buffer)));

    @Override
    public Type<BossBarTintPayload> type() {
        return TYPE;
    }
}
