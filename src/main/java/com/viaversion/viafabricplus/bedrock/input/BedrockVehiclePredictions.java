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

package com.viaversion.viafabricplus.bedrock.input;

import com.viaversion.viafabricplus.bedrock.render.BedrockActorState;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Entity;
import net.raphimc.viabedrock.api.model.VehiclePrediction;
import net.raphimc.viabedrock.api.model.VehiclePredictionContext;
import org.jetbrains.annotations.Nullable;

public final class BedrockVehiclePredictions {
    private static final VehiclePredictionSession SESSION = new VehiclePredictionSession();

    private BedrockVehiclePredictions() {}

    public static void register() {
        PayloadTypeRegistry.serverboundPlay().register(VehiclePredictionPayload.TYPE, VehiclePredictionPayload.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(VehiclePredictionContextPayload.TYPE, VehiclePredictionContextPayload.CODEC);
        ClientPlayConnectionEvents.INIT.register((listener, client) -> {
            SESSION.begin(listener);
            ClientPlayNetworking.registerReceiver(VehiclePredictionContextPayload.TYPE, (payload, context) -> {
                if (context.client().getConnection() == listener) {
                    if (SESSION.accept(listener, payload.context())) BedrockPhysicalReplay.controlChanged();
                }
            });
        });
        ClientPlayConnectionEvents.DISCONNECT.register((listener, client) -> SESSION.end(listener));
    }

    static @Nullable VehiclePredictionContext context(final LocalPlayer player) {
        return SESSION.context(player.connection);
    }

    public static @Nullable VehiclePrediction capture(final LocalPlayer player, final long frame) {
        if (!BedrockInputPermissions.isBedrockConnection() || !player.connection.hasClientLoaded()
                || !player.connection.getConnection().isConnected() || !ClientPlayNetworking.canSend(VehiclePredictionPayload.TYPE)
                || !BedrockActorState.supportsUniqueIds() || player.getVehicle() == null) {
            return null;
        }
        return SESSION.sample(player.connection, player, BedrockActorState.state(player.getVehicle().getUUID()), frame);
    }

    /** Whether the local player controls this entity as its client-predicted Bedrock vehicle. */
    public static boolean predicts(final Entity vehicle) {
        final LocalPlayer player = Minecraft.getInstance().player;
        return player != null && player.getVehicle() == vehicle && BedrockInputPermissions.isBedrockConnection()
                && BedrockActorState.supportsUniqueIds()
                && SESSION.predicts(player.connection, player, BedrockActorState.state(vehicle.getUUID()), vehicle);
    }
}
