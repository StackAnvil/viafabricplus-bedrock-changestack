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
import net.raphimc.viabedrock.api.model.NativeActorAttack;

public record NativeActorAttackPayload(NativeActorAttack attack) implements CustomPacketPayload {
    public static final Type<NativeActorAttackPayload> TYPE = new Type<>(Identifier.parse(NativeActorAttack.CHANNEL));
    public static final StreamCodec<RegistryFriendlyByteBuf, NativeActorAttackPayload> CODEC = CustomPacketPayload.codec(
            (payload, buffer) -> NativeActorAttack.TYPE.write(buffer, payload.attack),
            buffer -> new NativeActorAttackPayload(NativeActorAttack.TYPE.read(buffer)));

    @Override
    public Type<NativeActorAttackPayload> type() {
        return TYPE;
    }
}
