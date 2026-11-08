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
import net.raphimc.viabedrock.api.model.NativeCookingBundleAction;

public record NativeCookingBundlePayload(NativeCookingBundleAction action) implements CustomPacketPayload {
    public static final Type<NativeCookingBundlePayload> TYPE = new Type<>(Identifier.parse(NativeCookingBundleAction.CHANNEL));
    public static final StreamCodec<RegistryFriendlyByteBuf, NativeCookingBundlePayload> CODEC = CustomPacketPayload.codec(
            (payload, buffer) -> NativeCookingBundleAction.TYPE.write(buffer, payload.action),
            buffer -> new NativeCookingBundlePayload(NativeCookingBundleAction.TYPE.read(buffer)));

    @Override
    public Type<NativeCookingBundlePayload> type() { return TYPE; }
}
