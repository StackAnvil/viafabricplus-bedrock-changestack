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
import net.raphimc.viabedrock.api.model.UnderwaterMovementAttribute;

public record UnderwaterMovementPayload(UnderwaterMovementAttribute attribute) implements CustomPacketPayload {
    public static final Type<UnderwaterMovementPayload> TYPE = new Type<>(Identifier.parse(UnderwaterMovementAttribute.CHANNEL));
    public static final StreamCodec<RegistryFriendlyByteBuf, UnderwaterMovementPayload> CODEC = CustomPacketPayload.codec(
            (payload, buffer) -> UnderwaterMovementAttribute.TYPE.write(buffer, payload.attribute),
            buffer -> new UnderwaterMovementPayload(UnderwaterMovementAttribute.TYPE.read(buffer)));

    @Override
    public Type<UnderwaterMovementPayload> type() {
        return TYPE;
    }
}
