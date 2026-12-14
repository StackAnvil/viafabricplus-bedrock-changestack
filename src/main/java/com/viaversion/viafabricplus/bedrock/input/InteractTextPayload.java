/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.input;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.raphimc.viabedrock.api.model.HoveredActor;

/** The server's interact text for the hovered actor and held item, empty when the server offers no interaction. */
public record InteractTextPayload(String text) implements CustomPacketPayload {
    public static final Type<InteractTextPayload> TYPE = new Type<>(Identifier.parse(HoveredActor.INTERACT_TEXT_CHANNEL));
    public static final StreamCodec<RegistryFriendlyByteBuf, InteractTextPayload> CODEC =
        ByteBufCodecs.STRING_UTF8.map(InteractTextPayload::new, InteractTextPayload::text).cast();

    @Override
    public Type<InteractTextPayload> type() {
        return TYPE;
    }
}
