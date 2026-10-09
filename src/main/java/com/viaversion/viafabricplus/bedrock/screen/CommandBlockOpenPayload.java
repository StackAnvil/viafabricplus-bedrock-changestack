/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.screen;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.raphimc.viabedrock.api.model.CommandBlockOpen;

public record CommandBlockOpenPayload(CommandBlockOpen message) implements CustomPacketPayload {
    public static final Type<CommandBlockOpenPayload> TYPE = new Type<>(Identifier.parse(CommandBlockOpen.CHANNEL));
    public static final StreamCodec<RegistryFriendlyByteBuf, CommandBlockOpenPayload> CODEC = CustomPacketPayload.codec(
            (payload, buffer) -> CommandBlockOpen.TYPE.write(buffer, payload.message),
            buffer -> new CommandBlockOpenPayload(CommandBlockOpen.TYPE.read(buffer)));
    @Override public Type<CommandBlockOpenPayload> type() { return TYPE; }
}
