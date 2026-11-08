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
import net.raphimc.viabedrock.api.model.container.Container;

/** Capability marker. Input uses the ordered Java quick-craft phases. */
public record NativeInventoryDragPayload() implements CustomPacketPayload {
    public static final Type<NativeInventoryDragPayload> TYPE = new Type<>(Identifier.parse(Container.INCREMENTAL_DRAG_CHANNEL));
    public static final StreamCodec<RegistryFriendlyByteBuf, NativeInventoryDragPayload> CODEC = CustomPacketPayload.codec(
            (payload, buffer) -> {}, buffer -> {
                if (buffer.isReadable()) throw new IllegalArgumentException("Unexpected incremental drag fields");
                return new NativeInventoryDragPayload();
            });

    @Override
    public Type<NativeInventoryDragPayload> type() { return TYPE; }
}
