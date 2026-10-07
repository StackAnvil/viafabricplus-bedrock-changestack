/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.appearance;

import com.viaversion.viafabricplus.bedrock.ViaFabricPlusBedrock;
import io.netty.buffer.Unpooled;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.protocol.game.ClientboundLevelParticlesPacket;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.phys.Vec3;
import net.minecraft.server.packs.resources.ResourceManager;
import net.raphimc.viabedrock.api.model.NativeParticlePlaybackMessage;
import net.raphimc.viabedrock.api.model.NativeFishingBite;
import net.raphimc.viabedrock.api.model.NativeParticleRange;
import net.raphimc.viabedrock.api.model.MolangVariables;
import net.raphimc.viabedrock.protocol.model.Position3f;

import java.io.IOException;
import java.util.Map;
import java.util.List;
import java.util.function.Supplier;
import java.util.concurrent.CompletableFuture;

/** Server effects use accepted native resources, with their complete Java translation as a fallback. */
public final class BedrockServerParticles {
    private static final BedrockParticlePending FISHING_RESOURCES = new BedrockParticlePending(32);

    private BedrockServerParticles() {}

    /** Bite effects sample the current local hook and remain fixed in world space. */
    public static void fishingBite(final FishingHook hook) {
        final Minecraft minecraft = Minecraft.getInstance();
        final ClientLevel level = minecraft.level;
        if (level == null || hook.isRemoved() || level.getEntity(hook.getId()) != hook) return;
        final Position3f origin = NativeFishingBite.particleOrigin(
                new Position3f((float) hook.getX(), (float) hook.getY(), (float) hook.getZ()), (float) hook.getBoundingBox().minY);
        final Position3f direction = NativeFishingBite.particleDirection(hook.getBbWidth());
        final var camera = minecraft.gameRenderer.mainCamera();
        final var cameraPosition = camera.position();
        final Position3f renderedCamera = camera.isInitialized() ? new Position3f((float) cameraPosition.x(),
                (float) cameraPosition.y(), (float) cameraPosition.z()) : null;
        // Only the middle, legacy wake passes through Level's native distance gate.
        final List<String> effects = NativeParticleRange.contains(origin, renderedCamera, minecraft.options.renderDistance().get(),
                ViaFabricPlusBedrock.impl().settings().particleViewDistance().value(), false)
                ? NativeFishingBite.PARTICLE_EFFECTS
                : List.of(NativeFishingBite.PARTICLE_EFFECTS.getFirst(), NativeFishingBite.PARTICLE_EFFECTS.getLast());
        final var variables = new MolangVariables(List.of(new MolangVariables.Member("variable.direction",
                new MolangVariables.Members(List.of(new MolangVariables.Member("x", new MolangVariables.Scalar(direction.x())),
                        new MolangVariables.Member("y", new MolangVariables.Scalar(direction.y())),
                        new MolangVariables.Member("z", new MolangVariables.Scalar(direction.z())))))));
        if (!FISHING_RESOURCES.acquire()) {
            for (final String effect : effects) fishingFallback(effect, level, origin);
            return;
        }
        final ResourceManager manager = minecraft.getResourceManager();
        final long generation = BedrockServerResources.generation();
        final var prepared = new CompletableFuture<FishingParticles>();
        prepared.whenCompleteAsync((particles, error) -> {
            FISHING_RESOURCES.release();
            if (minecraft.level != level || minecraft.getResourceManager() != manager
                    || BedrockServerResources.generation() != generation) return;
            if (error != null) {
                ViaFabricPlusBedrock.impl().logger().debug("Could not prepare fishing particle resources", error);
                for (final String effect : effects) fishingFallback(effect, level, origin);
                return;
            }
            for (int index = 0; index < effects.size(); index++) {
                final String effect = effects.get(index);
                try {
                    BedrockParticlePlayback.play(particles.resources(), effect, particles.environments().get(index),
                            null, position(origin), null).whenComplete((started, failure) -> minecraft.execute(() -> {
                        if (failure != null || !Boolean.TRUE.equals(started)) fishingFallback(effect, level, origin);
                    }));
                } catch (RuntimeException unavailable) {
                    ViaFabricPlusBedrock.impl().logger().debug("Could not start fishing particle {}", effect, unavailable);
                    fishingFallback(effect, level, origin);
                }
            }
        }, minecraft::execute);
        try {
            Thread.ofVirtual().name("Bedrock fishing resources").start(() -> {
                try {
                    final var resources = BedrockServerResources.library(manager, BedrockBuiltinAssets.load());
                    final List<BedrockMolang> environments = effects.stream().map(_ -> {
                        final var environment = new BedrockMolang();
                        environment.variables(variables);
                        return environment;
                    }).toList();
                    prepared.complete(new FishingParticles(resources, environments));
                } catch (IOException | RuntimeException unavailable) {
                    prepared.completeExceptionally(unavailable);
                }
            });
        } catch (RuntimeException unavailable) {
            prepared.completeExceptionally(unavailable);
        }
    }

    private record FishingParticles(BedrockResourceLibrary resources, List<BedrockMolang> environments) {}

    private static void fishingFallback(final String effect, final ClientLevel level, final Position3f origin) {
        if (Minecraft.getInstance().level == level && effect.equals("minecraft:water_wake_particle")) {
            level.addParticle(ParticleTypes.FISHING, origin.x(), origin.y(), origin.z(), 0D, 0D, 0D);
        }
    }

    public static void accept(final NativeParticlePlaybackMessage message) {
        final Minecraft minecraft = Minecraft.getInstance();
        if (!minecraft.isSameThread()) { minecraft.execute(() -> accept(message)); return; }
        final ClientLevel level = minecraft.level;
        if (level == null) return;
        final Supplier<BedrockParticleAttachment> attachment;
        final Vec3 origin;
        if (message.actor() == null) {
            origin = position(message.origin());
            attachment = null;
        } else {
            final Entity actor = level.getEntity(message.actor().javaId());
            if (actor == null || !actor.getUUID().equals(message.actor().javaUuid()) || actor.isRemoved()) return;
            final Vec3 offset = position(message.effect().position());
            origin = Vec3.ZERO;
            attachment = () -> {
                if (minecraft.level != level || actor.isRemoved() || level.getEntity(actor.getId()) != actor) return null;
                final float partialTick = minecraft.getDeltaTracker().getGameTimeDeltaPartialTick(false);
                return new BedrockParticleAttachment(actor.getPosition(partialTick), actor.getYRot(partialTick), null,
                        actor.getInterpolatedBoundingBox(partialTick), queries(actor)).withOffset(offset);
            };
        }
        try {
            final var environment = new BedrockMolang();
            environment.variables(message.variables());
            BedrockParticlePlayback.play(BedrockServerResources.library(), message.effect().identifier(), environment,
                    null, origin, attachment).whenComplete((started, error) -> minecraft.execute(() -> {
                if (minecraft.level == level && (error != null || !Boolean.TRUE.equals(started))) fallback(message, level);
            }));
        } catch (IOException | RuntimeException invalid) {
            ViaFabricPlusBedrock.impl().logger().debug("Could not prepare server particle {}", message.effect().identifier(), invalid);
            fallback(message, level);
        }
    }

    private static Vec3 position(final Position3f position) {
        return new Vec3(position.x(), position.y(), position.z());
    }

    private static Map<String, Object> queries(final Entity actor) {
        return Map.of("is_alive", actor.isAlive(), "is_on_ground", actor.onGround(), "is_in_water", actor.isInWater(),
                "ground_speed", BedrockParticleQueries.groundSpeed(actor.getDeltaMovement()), "is_sneaking", actor.isShiftKeyDown(),
                "is_riding", actor.isPassenger(), "is_swimming", actor.isSwimming(),
                "is_gliding", actor instanceof LivingEntity living && living.isFallFlying());
    }

    private static void fallback(final NativeParticlePlaybackMessage message, final ClientLevel level) {
        final byte[] body = message.fallback();
        final Minecraft minecraft = Minecraft.getInstance();
        if (body.length == 0 || minecraft.level != level || minecraft.getConnection() == null) return;
        if (message.actor() != null) {
            final var actor = level.getEntity(message.actor().javaId());
            if (actor == null || actor.isRemoved() || !actor.getUUID().equals(message.actor().javaUuid())) return;
        }
        try {
            minecraft.getConnection().handleParticleEvent(decodeFallback(body, level.registryAccess()));
        } catch (RuntimeException invalid) {
            ViaFabricPlusBedrock.impl().logger().warn("Could not decode Java particle fallback {}", message.effect().identifier(), invalid);
        }
    }

    static ClientboundLevelParticlesPacket decodeFallback(final byte[] body, final RegistryAccess registries) {
        final var buffer = new RegistryFriendlyByteBuf(Unpooled.wrappedBuffer(body), registries);
        try {
            final var packet = ClientboundLevelParticlesPacket.STREAM_CODEC.decode(buffer);
            if (buffer.isReadable()) throw new IllegalArgumentException("Trailing Java particle fallback data");
            return packet;
        } finally { buffer.release(); }
    }
}
