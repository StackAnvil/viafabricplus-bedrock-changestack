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
import net.raphimc.viabedrock.api.model.BlockUsePrediction;

public record BlockUsePredictionPayload(BlockUsePrediction use, boolean withAirAdmission) implements CustomPacketPayload {
    public static final Type<BlockUsePredictionPayload> TYPE = new Type<>(Identifier.parse(BlockUsePrediction.CHANNEL));
    public static final StreamCodec<RegistryFriendlyByteBuf, BlockUsePredictionPayload> CODEC = CustomPacketPayload.codec(
        (payload, buffer) -> BlockUsePrediction.TYPE.write(buffer, payload.use),
        buffer -> new BlockUsePredictionPayload(BlockUsePrediction.TYPE.read(buffer)));

    public static final Type<BlockUsePredictionPayload> AIR_TYPE = new Type<>(Identifier.parse(BlockUsePrediction.AIR_CHANNEL));
    public static final StreamCodec<RegistryFriendlyByteBuf, BlockUsePredictionPayload> AIR_CODEC = CustomPacketPayload.codec(
        (payload, buffer) -> BlockUsePrediction.AIR_TYPE.write(buffer, payload.use),
        buffer -> new BlockUsePredictionPayload(BlockUsePrediction.AIR_TYPE.read(buffer), true));

    public BlockUsePredictionPayload(final BlockUsePrediction use) {
        this(use, false);
    }

    @Override
    public Type<BlockUsePredictionPayload> type() {
        return this.withAirAdmission ? AIR_TYPE : TYPE;
    }
}
