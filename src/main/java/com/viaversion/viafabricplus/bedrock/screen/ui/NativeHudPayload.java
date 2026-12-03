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
import net.raphimc.viabedrock.api.model.NativeHudInputs;

/** HUD scene inputs that the client resolves with its confirmed UI program. */
public record NativeHudPayload(NativeHudInputs inputs) implements CustomPacketPayload {
    public static final Type<NativeHudPayload> TYPE = new Type<>(Identifier.parse(NativeHudInputs.CHANNEL));
    public static final StreamCodec<RegistryFriendlyByteBuf, NativeHudPayload> CODEC = CustomPacketPayload.codec(
        (payload, buffer) -> NativeHudInputs.TYPE.write(buffer, payload.inputs),
        buffer -> new NativeHudPayload(NativeHudInputs.TYPE.read(buffer)));

    public enum Kind { ROOT, SCOREBOARD, CHAT, TITLE, ACTIONBAR, TOAST, MATCHMAKING }

    public Kind kind() { return Kind.valueOf(this.inputs.kind().name()); }

    @Override public Type<NativeHudPayload> type() { return TYPE; }
}
