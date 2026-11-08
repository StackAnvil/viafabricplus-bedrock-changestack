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
import net.raphimc.viabedrock.api.model.NativeCookingBundleResult;

public record NativeCookingBundleResultPayload(NativeCookingBundleResult result) implements CustomPacketPayload {
    public static final Type<NativeCookingBundleResultPayload> TYPE = new Type<>(Identifier.parse(NativeCookingBundleResult.CHANNEL));
    public static final StreamCodec<RegistryFriendlyByteBuf, NativeCookingBundleResultPayload> CODEC = CustomPacketPayload.codec(
            (payload, buffer) -> NativeCookingBundleResult.TYPE.write(buffer, payload.result),
            buffer -> new NativeCookingBundleResultPayload(NativeCookingBundleResult.TYPE.read(buffer)));

    @Override
    public Type<NativeCookingBundleResultPayload> type() { return TYPE; }
}
