/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.render;

import net.minecraft.client.Minecraft;
import net.minecraft.network.Connection;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.raphimc.viabedrock.api.model.NativeActorAttack;
import net.raphimc.viabedrock.protocol.model.Position3f;
import java.util.UUID;
import java.util.function.Function;
import net.raphimc.viabedrock.api.model.NativeActorPickingMessage;

import java.util.function.Predicate;

/** Negotiated picking targets on the current connection; actor physics stay untouched. */
public final class BedrockActorPicking {
    private static final BedrockActorPickingState STATE = new BedrockActorPickingState();

    private BedrockActorPicking() {}

    public static void accept(final Connection connection, final NativeActorPickingMessage message) {
        final long receivedGeneration = STATE.generation();
        Minecraft.getInstance().execute(() -> {
            final var listener = Minecraft.getInstance().getConnection();
            if (STATE.generation() == receivedGeneration && connection.isConnected()
                    && listener != null && listener.getConnection() == connection) {
                STATE.accept(receivedGeneration, message, BedrockActorState::lifetime, listener.getLocalGameProfile().id());
            }
        });
    }

    public static AABB bounds(final Entity proxy) {
        final var part = STATE.part(proxy.getUUID(), BedrockActorState::lifetime);
        return part == null ? null : bounds(proxy.getX(), proxy.getY(), proxy.getZ(), part);
    }

    static AABB bounds(final double x, final double y, final double z, final NativeActorPickingMessage.Part part) {
        return new AABB(x - part.widthX() * .5D, y, z - part.widthZ() * .5D,
                x + part.widthX() * .5D, y + part.height(), z + part.widthZ() * .5D);
    }

    public static Entity owner(final Entity proxy) {
        final var snapshot = STATE.proxyOwner(proxy.getUUID(), BedrockActorState::lifetime);
        return snapshot == null ? null : proxy.level().getEntity(snapshot.owner());
    }

    public static Predicate<Entity> filter(final Predicate<Entity> vanilla, final Entity camera) {
        return candidate -> STATE.eligible(candidate.getUUID(), BedrockActorState::lifetime, camera.getUUID(), uuid -> {
            final Entity owner = candidate.getUUID().equals(uuid) ? candidate : candidate.level().getEntity(uuid);
            return owner != null && !owner.isRemoved() && vanilla.test(owner);
        });
    }

    /** Replace the coordinate-free Java attack with one atomic, negotiated native attack. */
    public static boolean attack(final Entity target) {
        if (!ClientPlayNetworking.canSend(NativeActorAttackPayload.TYPE)) {
            return false;
        }
        final var attack = attack(target, Minecraft.getInstance().hitResult, BedrockActorState::lifetime,
                BedrockActorPicking::owner);
        if (attack == null) {
            return false;
        }
        ClientPlayNetworking.send(new NativeActorAttackPayload(attack));
        return true;
    }

    static NativeActorAttack attack(final Entity target, final HitResult picked, final Function<UUID, UUID> lifetimes,
                                    final Function<Entity, Entity> proxyOwner) {
        if (!(picked instanceof EntityHitResult hit) || hit.getEntity() != target) {
            return null;
        }
        final Entity owner = proxyOwner.apply(target);
        final UUID uuid = owner == null ? target.getUUID() : owner.getUUID();
        final UUID lifetime = lifetimes.apply(uuid);
        if (lifetime == null) {
            return null;
        }
        final var position = hit.getLocation();
        return new NativeActorAttack(target.getId(), uuid, lifetime,
                new Position3f((float) position.x, (float) position.y, (float) position.z));
    }

    public static void clear() {
        STATE.clear();
    }
}
