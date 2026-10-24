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
import net.raphimc.viabedrock.api.model.ActorMotionCommand;

public record ActorMotionPayload(ActorMotionCommand command) implements CustomPacketPayload {
    public static final Type<ActorMotionPayload> TYPE = new Type<>(Identifier.parse(ActorMotionCommand.CHANNEL));
    public static final StreamCodec<RegistryFriendlyByteBuf, ActorMotionPayload> CODEC = CustomPacketPayload.codec(
            (payload, buffer) -> ActorMotionCommand.TYPE.write(buffer, payload.command),
            buffer -> new ActorMotionPayload(ActorMotionCommand.TYPE.read(buffer)));

    @Override
    public Type<ActorMotionPayload> type() { return TYPE; }
}
