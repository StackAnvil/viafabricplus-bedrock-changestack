/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.screen.ui;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.raphimc.viabedrock.api.resourcepack.ui.NativeUiContext;

/** Confirms the UI program that resolves native UI inputs for the current resource generation. */
public record NativeUiContextPayload(NativeUiContext.Confirmation confirmation) implements CustomPacketPayload {
    public static final Type<NativeUiContextPayload> TYPE = new Type<>(Identifier.parse(NativeUiContext.CHANNEL));
    public static final StreamCodec<RegistryFriendlyByteBuf, NativeUiContextPayload> CODEC = CustomPacketPayload.codec(
        (payload, buffer) -> NativeUiContext.Confirmation.TYPE.write(buffer, payload.confirmation),
        buffer -> new NativeUiContextPayload(NativeUiContext.Confirmation.TYPE.read(buffer)));

    @Override
    public Type<NativeUiContextPayload> type() { return TYPE; }
}
