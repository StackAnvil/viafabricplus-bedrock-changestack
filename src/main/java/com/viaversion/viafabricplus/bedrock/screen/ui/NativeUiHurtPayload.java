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
import net.raphimc.viabedrock.api.model.NativeUiHurtEvent;

public record NativeUiHurtPayload(NativeUiHurtEvent event) implements CustomPacketPayload {
    public static final Type<NativeUiHurtPayload> TYPE = new Type<>(Identifier.parse(NativeUiHurtEvent.CHANNEL));
    public static final StreamCodec<RegistryFriendlyByteBuf, NativeUiHurtPayload> CODEC = CustomPacketPayload.codec(
        (payload, buffer) -> NativeUiHurtEvent.TYPE.write(buffer, payload.event),
        buffer -> new NativeUiHurtPayload(NativeUiHurtEvent.TYPE.read(buffer)));

    @Override
    public Type<NativeUiHurtPayload> type() { return TYPE; }
}
