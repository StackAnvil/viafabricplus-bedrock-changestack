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
import net.raphimc.viabedrock.api.model.NativeCookingHoldResult;

public record NativeCookingHoldResultPayload(NativeCookingHoldResult result) implements CustomPacketPayload {
    public static final Type<NativeCookingHoldResultPayload> TYPE = new Type<>(Identifier.parse(NativeCookingHoldResult.CHANNEL));
    public static final StreamCodec<RegistryFriendlyByteBuf, NativeCookingHoldResultPayload> CODEC = CustomPacketPayload.codec(
            (payload, buffer) -> NativeCookingHoldResult.TYPE.write(buffer, payload.result),
            buffer -> new NativeCookingHoldResultPayload(NativeCookingHoldResult.TYPE.read(buffer)));

    @Override
    public Type<NativeCookingHoldResultPayload> type() { return TYPE; }
}
