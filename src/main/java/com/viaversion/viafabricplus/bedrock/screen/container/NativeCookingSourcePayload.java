/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.screen.container;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.raphimc.viabedrock.api.model.NativeCookingSourceAction;

public record NativeCookingSourcePayload(NativeCookingSourceAction action) implements CustomPacketPayload {
    public static final Type<NativeCookingSourcePayload> TYPE = new Type<>(Identifier.parse(NativeCookingSourceAction.CHANNEL));
    public static final StreamCodec<RegistryFriendlyByteBuf, NativeCookingSourcePayload> CODEC = CustomPacketPayload.codec(
            (payload, buffer) -> NativeCookingSourceAction.TYPE.write(buffer, payload.action),
            buffer -> new NativeCookingSourcePayload(NativeCookingSourceAction.TYPE.read(buffer)));

    @Override
    public Type<NativeCookingSourcePayload> type() { return TYPE; }
}
