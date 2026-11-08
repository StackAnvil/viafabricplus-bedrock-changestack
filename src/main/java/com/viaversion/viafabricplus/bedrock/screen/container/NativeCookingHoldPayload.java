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
import net.raphimc.viabedrock.api.model.NativeCookingHoldAction;

public record NativeCookingHoldPayload(NativeCookingHoldAction action) implements CustomPacketPayload {
    public static final Type<NativeCookingHoldPayload> TYPE = new Type<>(Identifier.parse(NativeCookingHoldAction.CHANNEL));
    public static final StreamCodec<RegistryFriendlyByteBuf, NativeCookingHoldPayload> CODEC = CustomPacketPayload.codec(
            (payload, buffer) -> NativeCookingHoldAction.TYPE.write(buffer, payload.action),
            buffer -> new NativeCookingHoldPayload(NativeCookingHoldAction.TYPE.read(buffer)));

    @Override
    public Type<NativeCookingHoldPayload> type() { return TYPE; }
}
