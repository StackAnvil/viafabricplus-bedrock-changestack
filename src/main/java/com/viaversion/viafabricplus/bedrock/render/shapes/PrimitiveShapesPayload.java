/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.render.shapes;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.raphimc.viabedrock.api.model.PrimitiveShapesMessage;

public record PrimitiveShapesPayload(PrimitiveShapesMessage message) implements CustomPacketPayload {
    public static final Type<PrimitiveShapesPayload> TYPE = new Type<>(Identifier.parse(PrimitiveShapesMessage.CHANNEL));
    public static final StreamCodec<RegistryFriendlyByteBuf, PrimitiveShapesPayload> CODEC = CustomPacketPayload.codec(
        (payload, buffer) -> PrimitiveShapesMessage.TYPE.write(buffer, payload.message),
        buffer -> new PrimitiveShapesPayload(PrimitiveShapesMessage.TYPE.read(buffer)));

    @Override
    public Type<PrimitiveShapesPayload> type() {
        return TYPE;
    }
}
