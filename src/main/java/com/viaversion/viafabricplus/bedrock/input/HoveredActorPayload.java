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
import net.raphimc.viabedrock.api.model.HoveredActor;

public record HoveredActorPayload(HoveredActor actor) implements CustomPacketPayload {
    public static final Type<HoveredActorPayload> TYPE = new Type<>(Identifier.parse(HoveredActor.CHANNEL));
    public static final StreamCodec<RegistryFriendlyByteBuf, HoveredActorPayload> CODEC = CustomPacketPayload.codec(
        (payload, buffer) -> HoveredActor.TYPE.write(buffer, payload.actor),
        buffer -> new HoveredActorPayload(HoveredActor.TYPE.read(buffer)));

    @Override
    public Type<HoveredActorPayload> type() {
        return TYPE;
    }
}
