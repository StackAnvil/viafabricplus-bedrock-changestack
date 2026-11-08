/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.input;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/** Server inventory Use completion, without the local countdown's consumption effects. */
public record ItemUseStopPayload() implements CustomPacketPayload {
    public static final Type<ItemUseStopPayload> TYPE = new Type<>(Identifier.parse("viabedrock:item_use_stop"));
    public static final StreamCodec<RegistryFriendlyByteBuf, ItemUseStopPayload> CODEC = StreamCodec.unit(new ItemUseStopPayload());

    @Override
    public Type<ItemUseStopPayload> type() {
        return TYPE;
    }
}
