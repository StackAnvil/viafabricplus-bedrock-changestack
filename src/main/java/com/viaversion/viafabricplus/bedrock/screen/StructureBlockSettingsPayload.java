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
import net.raphimc.viabedrock.api.model.StructureBlockSettings;

public record StructureBlockSettingsPayload(StructureBlockSettings settings) implements CustomPacketPayload {
    public static final Type<StructureBlockSettingsPayload> TYPE = new Type<>(Identifier.parse(StructureBlockSettings.CHANNEL));
    public static final StreamCodec<RegistryFriendlyByteBuf, StructureBlockSettingsPayload> CODEC = CustomPacketPayload.codec(
            (payload, buffer) -> StructureBlockSettings.TYPE.write(buffer, payload.settings),
            buffer -> new StructureBlockSettingsPayload(StructureBlockSettings.TYPE.read(buffer)));
    @Override public Type<StructureBlockSettingsPayload> type() { return TYPE; }
}
