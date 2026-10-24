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
import net.raphimc.viabedrock.api.model.NativeCookingAction;

public record NativeCookingActionPayload(NativeCookingAction action) implements CustomPacketPayload {
    public static final Type<NativeCookingActionPayload> TYPE = new Type<>(Identifier.parse(NativeCookingAction.CHANNEL));
    public static final StreamCodec<RegistryFriendlyByteBuf, NativeCookingActionPayload> CODEC = CustomPacketPayload.codec(
            (payload, buffer) -> NativeCookingAction.TYPE.write(buffer, payload.action),
            buffer -> new NativeCookingActionPayload(NativeCookingAction.TYPE.read(buffer)));

    @Override
    public Type<NativeCookingActionPayload> type() { return TYPE; }
}
