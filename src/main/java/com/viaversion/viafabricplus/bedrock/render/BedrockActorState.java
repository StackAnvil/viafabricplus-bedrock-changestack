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

import com.viaversion.viafabricplus.bedrock.appearance.BedrockEntityResources;
import com.viaversion.viafabricplus.bedrock.appearance.BedrockMolangColor;
import com.viaversion.viafabricplus.bedrock.movement.replay.PhysicalReplayContext;
import net.minecraft.client.Minecraft;
import net.minecraft.network.Connection;
import net.raphimc.viabedrock.api.model.NativeActorMessage;
import net.raphimc.viabedrock.api.model.ActorSpatialCommand;
import net.raphimc.viabedrock.api.model.NativeMovementSources;
import net.raphimc.viabedrock.protocol.model.Position3f;
import net.minecraft.client.multiplayer.ClientLevel;
import net.raphimc.viabedrock.api.model.NativeActorBoundsMessage;
import net.raphimc.viabedrock.api.model.NativeActorStates;
import net.raphimc.viabedrock.api.model.NativeAnimationControllers;
import net.raphimc.viabedrock.api.model.NativeAnimationMessage;
import net.raphimc.viabedrock.protocol.data.enums.bedrock.ActorFlags;

import java.util.UUID;
import java.util.function.Consumer;

/** Native actor inputs received on the current Minecraft connection's client thread. */
public final class BedrockActorState {
    private static final NativeActorStates ACTORS = new NativeActorStates();
    private static volatile long generation;
    private static boolean uniqueIdsAvailable;

    private BedrockActorState() {}

    public static void accept(final Connection connection, final NativeActorMessage message) {
        accept(connection, localPlayer -> {
            // Start resolving the client entity definition when the server adds the actor, so a short-lived
            // projectile does not spend its whole life hidden while its definition loads on first sight.
            if (message instanceof NativeActorMessage.Snapshot snapshot)
                BedrockEntityResources.get(BedrockActorResources.get(), snapshot.identifier());
            apply(message, localPlayer);
        });
    }

    public static void accept(final Connection connection, final NativeActorBoundsMessage message) {
        accept(connection, localPlayer -> apply(message, localPlayer));
    }

    public static void accept(final Connection connection, final ActorSpatialCommand message) {
        accept(connection, localPlayer -> apply(message, localPlayer));
    }

    static void apply(final ActorSpatialCommand message, final UUID localPlayer) {
        ACTORS.apply(message, localPlayer);
    }

    static void apply(final NativeActorBoundsMessage message, final UUID localPlayer) {
        ACTORS.apply(message, localPlayer);
    }

    public static NativeMovementSources movement(final UUID uuid) { return ACTORS.movement(uuid); }

    public static void beforePhysics(final ClientLevel level) {
        if (PhysicalReplayContext.replaying()) return;
        ACTORS.forEachMovement((uuid, sources) -> {
            final var actor = level.getEntity(sources.command().entityId());
            if (actor != null && !actor.isRemoved() && actor.getUUID().equals(uuid)) {
                sources.beforePhysics(new Position3f((float) actor.getX(), (float) actor.getY() + sources.command().originOffset(), (float) actor.getZ()));
            }
        });
    }

    public static NativeActorBoundsMessage bounds(final UUID uuid) { return ACTORS.bounds(uuid); }

    public static void accept(final Connection connection, final NativeAnimationMessage message) {
        accept(connection, localPlayer -> ACTORS.apply(message, localPlayer));
    }

    private static void accept(final Connection connection, final Consumer<UUID> update) {
        final long receivedGeneration = generation;
        Minecraft.getInstance().execute(() -> {
            final var listener = Minecraft.getInstance().getConnection();
            if (generation == receivedGeneration && connection.isConnected()
                    && listener != null && listener.getConnection() == connection) {
                update.accept(listener.getLocalGameProfile().id());
            }
        });
    }

    static void apply(final NativeActorMessage message, final UUID localPlayer) {
        if (message instanceof NativeActorMessage.Snapshot snapshot) uniqueIdsAvailable = snapshot.uniqueId() != null;
        ACTORS.apply(message, localPlayer);
    }

    public static int minecartFuse(final UUID uuid) {
        return ACTORS.minecartFuse(uuid);
    }

    public static NativeActorMessage.Snapshot state(final UUID uuid) {
        return PhysicalReplayContext.actor(uuid, () -> ACTORS.get(uuid));
    }

    public static NativeActorMessage.Snapshot stateByRuntimeId(final long runtimeId) {
        return ACTORS.getByRuntimeId(runtimeId);
    }

    public static boolean supportsUniqueIds() { return uniqueIdsAvailable; }

    public static UUID uuidByUniqueId(final long uniqueId) {
        return ACTORS.uuidByUniqueId(uniqueId);
    }

    public static UUID lifetime(final UUID uuid) {
        final var state = state(uuid);
        return state == null ? null : state.lifetime();
    }

    /** Ownership checks use the current registry even while physics reads restored metadata. */
    public static UUID liveLifetime(final UUID uuid) {
        final var state = ACTORS.get(uuid);
        return state == null ? null : state.lifetime();
    }

    public static NativeAnimationControllers animations(final UUID uuid) {
        return ACTORS.animations(uuid);
    }

    public static boolean isCharging(final UUID uuid) {
        final var state = state(uuid);
        return state != null && state.flags().contains(ActorFlags.CHARGING);
    }

    public static boolean isBlocking(final UUID uuid, final boolean javaBlocking) {
        final var state = state(uuid);
        return state == null ? javaBlocking : state.flags().contains(ActorFlags.BLOCKING);
    }

    public static void tick() {
        ACTORS.tick();
    }

    public static float shieldBlockingBob(final UUID uuid, final float frameAlpha) {
        return ACTORS.shieldBlockingBob(uuid, frameAlpha);
    }

    public static BedrockMolangColor spellColor(final UUID uuid, final UUID lifetime) {
        final var state = state(uuid);
        return state != null && state.lifetime().equals(lifetime) && state.spellColor() != null
                ? BedrockMolangColor.fromArgb(state.spellColor()) : BedrockMolangColor.ZERO;
    }

    public static void clear() {
        generation++;
        ACTORS.clear();
        uniqueIdsAvailable = false;
    }
}
