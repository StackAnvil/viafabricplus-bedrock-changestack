/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.screen.form;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.raphimc.viabedrock.api.model.ServerSettingsFormMessage;

public record ServerSettingsFormPayload(ServerSettingsFormMessage message) implements CustomPacketPayload {
    public static final Type<ServerSettingsFormPayload> TYPE = new Type<>(Identifier.parse(ServerSettingsFormMessage.CHANNEL));
    public static final StreamCodec<RegistryFriendlyByteBuf, ServerSettingsFormPayload> CODEC = CustomPacketPayload.codec(
        (payload, buffer) -> ServerSettingsFormMessage.TYPE.write(buffer, payload.message),
        buffer -> new ServerSettingsFormPayload(ServerSettingsFormMessage.TYPE.read(buffer)));

    @Override
    public Type<ServerSettingsFormPayload> type() {
        return TYPE;
    }
}
