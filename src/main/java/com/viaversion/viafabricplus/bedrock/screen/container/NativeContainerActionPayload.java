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
import net.raphimc.viabedrock.api.model.NativeContainerAction;
import net.raphimc.viabedrock.api.model.NativeContainerMessage;

public record NativeContainerActionPayload(NativeContainerAction action)
        implements CustomPacketPayload {
    public static final Type<NativeContainerActionPayload> TYPE =
            new Type<>(Identifier.parse(NativeContainerMessage.CURRENT_CHANNEL));
    public static final StreamCodec<RegistryFriendlyByteBuf, NativeContainerActionPayload> CODEC =
            CustomPacketPayload.codec(
                    (payload, buffer) -> NativeContainerAction.TYPE.write(buffer, payload.action),
                    buffer ->
                            new NativeContainerActionPayload(
                                    NativeContainerAction.TYPE.read(buffer)));

    @Override
    public Type<NativeContainerActionPayload> type() {
        return TYPE;
    }
}
