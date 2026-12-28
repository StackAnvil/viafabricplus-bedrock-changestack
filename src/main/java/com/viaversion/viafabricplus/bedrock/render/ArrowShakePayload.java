/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2021-2026 the original authors
 *                         - Florian Reuth <git@florianreuth.de>
 *                         - RK_01/RaphiMC
 * Copyright (C) 2023-2026 ViaVersion and contributors
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>.
 */

package com.viaversion.viafabricplus.bedrock.render;

import com.viaversion.viafabricplus.bedrock.input.BedrockInputPermissions;
import java.util.UUID;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;

public record ArrowShakePayload(UUID uuid, int ticks) implements CustomPacketPayload {
    private static final Type<ArrowShakePayload> TYPE = new Type<>(Identifier.parse("viabedrock:arrow_shake"));
    static final StreamCodec<RegistryFriendlyByteBuf, ArrowShakePayload> CODEC = CustomPacketPayload.codec(
            (payload, buffer) -> buffer.writeUUID(payload.uuid).writeVarInt(payload.ticks),
            buffer -> new ArrowShakePayload(buffer.readUUID(), buffer.readVarInt()));

    public static void register() {
        PayloadTypeRegistry.clientboundPlay().register(TYPE, CODEC);
        ClientPlayConnectionEvents.INIT.register((listener, client) ->
                ClientPlayNetworking.registerReceiver(TYPE, (payload, context) -> {
                    if (client.getConnection() == listener && client.level != null && BedrockInputPermissions.isBedrockConnection()) {
                        payload.apply(client.level.getEntity(payload.uuid));
                    }
                }));
    }

    void apply(final Entity entity) {
        if (entity instanceof AbstractArrow arrow && !arrow.isRemoved() && this.uuid.equals(arrow.getUUID())) {
            arrow.shakeTime = Math.max(0, this.ticks);
        }
    }

    @Override
    public Type<ArrowShakePayload> type() {
        return TYPE;
    }
}
