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

package com.viaversion.viafabricplus.bedrock.screen.ui;

import com.viaversion.viafabricplus.bedrock.render.BedrockActorState;
import java.util.Objects;
import java.util.UUID;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.network.Connection;
import net.minecraft.world.entity.LivingEntity;
import net.raphimc.viabedrock.api.model.NativeUiHurtEvent;
import net.raphimc.viabedrock.api.model.NativeUiHurtState;
import net.raphimc.viabedrock.protocol.data.enums.bedrock.generated.ActorEvent;

/** The native pending check belongs to the current player, including while no screen can close. */
public final class BedrockNativeUiHurt {
    private static final NativeUiHurtState STATE = new NativeUiHurtState();
    private static Connection owner;
    private static UUID lifetime;
    private static UUID mountLifetime;
    private static int mountTick;

    private BedrockNativeUiHurt() {}

    public static void register() {
        PayloadTypeRegistry.clientboundPlay().register(NativeUiHurtPayload.TYPE, NativeUiHurtPayload.CODEC);
        ClientPlayConnectionEvents.INIT.register((listener, client) ->
            ClientPlayNetworking.registerReceiver(NativeUiHurtPayload.TYPE, (payload, context) ->
                client.execute(() -> apply(listener.getConnection(), payload.event(), client))));
        ClientPlayConnectionEvents.DISCONNECT.register((listener, client) -> {
            if (listener.getConnection() == owner) {
                STATE.clear();
                mountLifetime = null;
                owner = null;
                lifetime = null;
            }
        });
        ClientTickEvents.START_CLIENT_TICK.register(BedrockNativeUiHurt::tick);
    }

    private static void synchronize(final Minecraft client) {
        final var listener = client.getConnection();
        final Connection current = listener == null || client.level == null || client.player == null
            || !listener.getConnection().isConnected() ? null : listener.getConnection();
        final UUID currentLifetime = current == null ? null : BedrockActorState.lifetime(client.player.getUUID());
        if (current != owner || !Objects.equals(currentLifetime, lifetime)) {
            STATE.clear();
            mountLifetime = null;
            owner = current;
            lifetime = currentLifetime;
        }
    }

    static void apply(final Connection expected, final NativeUiHurtEvent event, final Minecraft client) {
        synchronize(client);
        if (owner == null || expected != owner) return;
        if (event.lifetime().equals(lifetime)) {
            STATE.accept(event);
        } else if (event.event() == ActorEvent.HURT_WITHOUT_RECEIVING_DAMAGE.getValue()
                && client.player.getVehicle() instanceof LivingEntity mount
                && event.lifetime().equals(BedrockActorState.lifetime(mount.getUUID()))) {
            // Keep the cue local to the health row. The mount itself must not flash red.
            mountLifetime = event.lifetime();
            mountTick = mount.tickCount;
        }
    }

    static int mountHurtTime(final LivingEntity mount) {
        if (mountLifetime != null && mountTick == mount.tickCount && mountLifetime.equals(BedrockActorState.lifetime(mount.getUUID()))) {
            return 10;
        }
        return mount.hurtTime;
    }

    static void tick(final Minecraft client) {
        synchronize(client);
        if (owner == null || lifetime == null) return;
        final var screen = client.gui.screen();
        final boolean policy = screen instanceof NativeUiScreen nativeScreen && nativeScreen.closeOnPlayerHurt();
        if (STATE.tick(policy) && client.gui.screen() == screen) screen.onClose();
    }
}
