/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.screen.npc;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.raphimc.viabedrock.api.model.NativeNpcDialogueMessage;

public record NativeNpcEditorPayload(NativeNpcDialogueMessage message) implements CustomPacketPayload {
    public static final Type<NativeNpcEditorPayload> TYPE = new Type<>(Identifier.parse(NativeNpcDialogueMessage.EDITOR_CHANNEL));
    public static final StreamCodec<RegistryFriendlyByteBuf, NativeNpcEditorPayload> CODEC = CustomPacketPayload.codec(
        (payload, buffer) -> NativeNpcDialogueMessage.TYPE.write(buffer, payload.message),
        buffer -> new NativeNpcEditorPayload(NativeNpcDialogueMessage.TYPE.read(buffer)));

    @Override
    public Type<NativeNpcEditorPayload> type() { return TYPE; }
}
