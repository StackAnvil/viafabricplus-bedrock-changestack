/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.input;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.raphimc.viabedrock.api.model.MovementEffect;

public record MovementEffectPayload(MovementEffect effect) implements CustomPacketPayload {
    public static final Type<MovementEffectPayload> TYPE = new Type<>(Identifier.parse(MovementEffect.CHANNEL));
    public static final StreamCodec<RegistryFriendlyByteBuf, MovementEffectPayload> CODEC = CustomPacketPayload.codec(
        (payload, buffer) -> MovementEffect.TYPE.write(buffer, payload.effect),
        buffer -> new MovementEffectPayload(MovementEffect.TYPE.read(buffer)));

    @Override
    public Type<MovementEffectPayload> type() {
        return TYPE;
    }
}
