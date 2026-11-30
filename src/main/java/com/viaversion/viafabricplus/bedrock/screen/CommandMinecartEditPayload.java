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
import net.raphimc.viabedrock.api.model.CommandMinecartEdit;

public record CommandMinecartEditPayload(CommandMinecartEdit edit) implements CustomPacketPayload {
    public static final Type<CommandMinecartEditPayload> TYPE = new Type<>(Identifier.parse(CommandMinecartEdit.CHANNEL));
    public static final StreamCodec<RegistryFriendlyByteBuf, CommandMinecartEditPayload> CODEC = CustomPacketPayload.codec(
            (payload, buffer) -> CommandMinecartEdit.TYPE.write(buffer, payload.edit),
            buffer -> new CommandMinecartEditPayload(CommandMinecartEdit.TYPE.read(buffer)));
    @Override public Type<CommandMinecartEditPayload> type() { return TYPE; }
}
