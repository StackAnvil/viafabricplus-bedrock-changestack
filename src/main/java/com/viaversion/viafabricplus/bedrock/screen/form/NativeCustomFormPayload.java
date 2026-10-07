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
import net.raphimc.viabedrock.api.model.NativeFormMessage;

/** Separately negotiated from the original action-form renderer. */
public record NativeCustomFormPayload(NativeFormMessage message) implements CustomPacketPayload {
    public static final Type<NativeCustomFormPayload> TYPE = new Type<>(Identifier.parse(NativeFormMessage.CUSTOM_CHANNEL));
    public static final StreamCodec<RegistryFriendlyByteBuf, NativeCustomFormPayload> CODEC = CustomPacketPayload.codec(
        (payload, buffer) -> NativeFormMessage.TYPE.write(buffer, payload.message),
        buffer -> new NativeCustomFormPayload(NativeFormMessage.TYPE.read(buffer)));

    @Override
    public Type<NativeCustomFormPayload> type() {
        return TYPE;
    }
}
