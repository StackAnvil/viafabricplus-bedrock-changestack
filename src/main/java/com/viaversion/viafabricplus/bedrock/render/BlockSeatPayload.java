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
import net.minecraft.world.entity.Interaction;
import net.minecraft.world.entity.LivingEntity;

/** Finish the preceding position sync without interpolating the actor into its block seat. */
public record BlockSeatPayload(UUID uuid) implements CustomPacketPayload {
    private static final Type<BlockSeatPayload> TYPE = new Type<>(Identifier.parse("viabedrock:block_seat"));
    static final StreamCodec<RegistryFriendlyByteBuf, BlockSeatPayload> CODEC = CustomPacketPayload.codec(
            (payload, buffer) -> buffer.writeUUID(payload.uuid),
            buffer -> new BlockSeatPayload(buffer.readUUID()));

    public static void register() {
        PayloadTypeRegistry.clientboundPlay().register(TYPE, CODEC);
        ClientPlayConnectionEvents.INIT.register((listener, client) ->
                ClientPlayNetworking.registerReceiver(TYPE, (payload, context) -> {
                    if (client.getConnection() == listener && client.level != null && BedrockInputPermissions.isBedrockConnection()) {
                        payload.apply(client.level.getEntity(payload.uuid));
                    }
                }));
    }

    void apply(final Entity actor) {
        if (actor == null || !this.uuid.equals(actor.getUUID()) || actor.isRemoved() || actor.isPassenger()) return;
        final var interpolation = actor.getInterpolation();
        final var target = interpolation.target();
        final float yaw = target == null ? actor.getYRot() : target.yRot();
        interpolation.cancel();
        if (target == null) actor.setOldPosAndRot();
        else actor.snapTo(target.position(), yaw, target.xRot());
        actor.resetFallDistance();
        actor.lerpHeadTo(yaw);
        actor.setYHeadRot(yaw);
        if (actor instanceof LivingEntity living) {
            living.yHeadRotO = yaw;
            living.yBodyRot = yaw;
            living.yBodyRotO = yaw;
        } else if (actor instanceof Interaction proxy) {
            SpawnBodyYawPayload.clear(proxy);
        }
    }

    @Override
    public Type<BlockSeatPayload> type() {
        return TYPE;
    }
}
