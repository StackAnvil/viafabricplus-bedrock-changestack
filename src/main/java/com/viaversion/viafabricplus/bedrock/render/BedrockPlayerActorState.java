/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.render;

import com.viaversion.viafabricplus.bedrock.appearance.BedrockMolangColor;
import com.viaversion.viaversion.api.connection.StorableObject;
import com.viaversion.viaversion.api.connection.UserConnection;
import net.raphimc.viabedrock.api.model.entity.PlayerEntity;
import net.raphimc.viabedrock.protocol.data.enums.bedrock.ActorFlags;
import net.raphimc.viabedrock.protocol.data.enums.bedrock.ActorDataIds;
import net.raphimc.viabedrock.protocol.types.entitydata.EntityDataTypesBedrock;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** Immutable actor inputs published by the connection's network thread for rendering. */
public final class BedrockPlayerActorState implements StorableObject {
    private final Map<UUID, State> players = new ConcurrentHashMap<>();

    private BedrockPlayerActorState() {}

    /**
     * Called after ViaBedrock accepts metadata, while its entity state is still on the network
     * thread.
     */
    public static void update(final UserConnection connection, final PlayerEntity player) {
        BedrockPlayerActorState store = connection.get(BedrockPlayerActorState.class);
        if (store == null) {
            store = new BedrockPlayerActorState();
            connection.put(store);
        }
        store.players.put(
                player.javaUuid(),
                new State(player, player.entityFlags().contains(ActorFlags.CHARGING), spellColor(player), player.entityProperties(),
                        metadata(player, ActorDataIds.VARIANT), metadata(player, ActorDataIds.MARK_VARIANT)));
    }

    public static void remove(final UserConnection connection, final PlayerEntity player) {
        final BedrockPlayerActorState store = connection.get(BedrockPlayerActorState.class);
        if (store != null)
            store.players.computeIfPresent(
                    player.javaUuid(), (_, state) -> state.owner() == player ? null : state);
    }

    /** The network actor identity controls the lifetime of retained render components. */
    public static PlayerEntity owner(final UserConnection connection, final UUID playerUuid) {
        final BedrockPlayerActorState store = connection == null ? null : connection.get(BedrockPlayerActorState.class);
        final State state = store == null ? null : store.players.get(playerUuid);
        return state == null ? null : state.owner();
    }

    public static boolean isCharging(final UserConnection connection, final UUID playerUuid) {
        if (connection == null) return false;
        final BedrockPlayerActorState store = connection.get(BedrockPlayerActorState.class);
        final State state = store == null ? null : store.players.get(playerUuid);
        return state != null && state.charging();
    }

    /** Read the current network snapshot only while the original actor remains registered. */
    public static BedrockMolangColor spellColor(final UserConnection connection, final PlayerEntity owner) {
        final BedrockPlayerActorState store = connection == null ? null : connection.get(BedrockPlayerActorState.class);
        final State state = store == null || owner == null ? null : store.players.get(owner.javaUuid());
        return state != null && state.owner() == owner ? state.spellColor() : BedrockMolangColor.ZERO;
    }

    private static BedrockMolangColor spellColor(final PlayerEntity player) {
        final var data = player.entityData().get(ActorDataIds.DATA_SPELL_CASTING_COLOR);
        return data != null && data.dataType() == EntityDataTypesBedrock.INT && data.value() instanceof Integer color
                ? BedrockMolangColor.fromArgb(color) : BedrockMolangColor.ZERO;
    }

    public static State state(final UserConnection connection, final UUID playerUuid) {
        final BedrockPlayerActorState store = connection == null ? null : connection.get(BedrockPlayerActorState.class);
        return store == null ? null : store.players.get(playerUuid);
    }

    private static int metadata(final PlayerEntity player, final ActorDataIds id) {
        final var value = player.entityData().get(id);
        return value != null && value.value() instanceof Number number ? number.intValue() : 0;
    }

    public record State(PlayerEntity owner, boolean charging, BedrockMolangColor spellColor, Map<String, Object> properties, int variant, int markVariant) {}
}
