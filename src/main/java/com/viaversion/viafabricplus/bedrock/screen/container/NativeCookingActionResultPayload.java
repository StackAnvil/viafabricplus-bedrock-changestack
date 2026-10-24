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
import net.raphimc.viabedrock.api.model.NativeCookingActionResult;

public record NativeCookingActionResultPayload(NativeCookingActionResult result) implements CustomPacketPayload {
    public static final Type<NativeCookingActionResultPayload> TYPE = new Type<>(Identifier.parse(NativeCookingActionResult.CHANNEL));
    public static final StreamCodec<RegistryFriendlyByteBuf, NativeCookingActionResultPayload> CODEC = CustomPacketPayload.codec(
            (payload, buffer) -> NativeCookingActionResult.TYPE.write(buffer, payload.result),
            buffer -> new NativeCookingActionResultPayload(NativeCookingActionResult.TYPE.read(buffer)));

    @Override
    public Type<NativeCookingActionResultPayload> type() { return TYPE; }
}
