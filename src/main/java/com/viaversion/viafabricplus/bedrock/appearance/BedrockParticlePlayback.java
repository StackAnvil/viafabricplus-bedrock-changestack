/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.appearance;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.vertex.PoseStack;
import com.viaversion.viafabricplus.bedrock.ViaFabricPlusBedrock;
import com.viaversion.viafabricplus.bedrock.injection.mixin.features.particle.MixinBedrockParticleRenderType;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.state.level.ParticleGroupRenderState;
import net.minecraft.client.renderer.state.level.ParticlesRenderState;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Supplier;

/** Bounded Bedrock emitters and rectangular billboards in the world's particle render pass. */
public final class BedrockParticlePlayback {
    private static final int MAX_PARTICLES = 16384;
    private static final long MAX_IMAGE_BYTES = 64L * 1024 * 1024;
    private static final AtomicLong GENERATION = new AtomicLong(), IMAGE_BYTES = new AtomicLong();
    private static final AtomicInteger PENDING = new AtomicInteger();
    private static final ExecutorService DECODER = Executors.newSingleThreadExecutor(
            Thread.ofPlatform().daemon().name("Bedrock particle decoder").factory());
    private static final Map<Key, CompletableFuture<Loaded>> ASSETS = new HashMap<>();
    private static final List<Playing> EMITTERS = new ArrayList<>();
    private static long textureSequence;
    private static double previousClock = Double.NaN;
    private static ClientLevel level;

    private BedrockParticlePlayback() {}

    static void play(final BedrockResourceLibrary resources, final String event, final BedrockMolang environment,
                     final BedrockMolang.Program initialization, final Supplier<Vec3> origin, final Supplier<AABB> bounds) {
        final Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null || EMITTERS.size() >= 512 || PENDING.incrementAndGet() > 32) {
            if (minecraft.level != null && EMITTERS.size() < 512) PENDING.decrementAndGet();
            return;
        }
        final long generation = GENERATION.get();
        final ClientLevel requestedLevel = minecraft.level;
        final Key key = new Key(resources, event);
        CompletableFuture<Loaded> asset = ASSETS.get(key);
        if (asset == null) {
            if (ASSETS.size() >= 128) { PENDING.decrementAndGet(); return; }
            asset = new CompletableFuture<>();
            ASSETS.put(key, asset);
            final var loading = asset;
            DECODER.execute(() -> load(key, generation, loading));
        }
        asset.whenComplete((loaded, error) -> minecraft.execute(() -> {
            try {
                if (error != null || generation != GENERATION.get() || minecraft.level != requestedLevel || EMITTERS.size() >= 512) return;
                final Vec3 position = origin.get();
                if (!valid(position)) return;
                environment.evaluate(initialization, 0);
                final var emitter = loaded.effect.emitter(environment, ThreadLocalRandom.current());
                EMITTERS.add(new Playing(loaded, emitter, origin, bounds));
            } catch (RuntimeException invalid) {
                ViaFabricPlusBedrock.impl().logger().warn("Could not initialize Bedrock particle {}", event, invalid);
            } finally { PENDING.decrementAndGet(); }
        }));
    }

    private static void load(final Key key, final long generation, final CompletableFuture<Loaded> result) {
        long bytes = 0;
        try {
            final var document = key.resources.particle(key.event);
            if (document == null) throw new IOException("Missing particle effect: " + key.event);
            final var effect = BedrockParticleEffect.read(document);
            final var image = BedrockParticleTexture.read(key.resources.particleTexture(effect.texture));
            bytes = (long) image.getWidth() * image.getHeight() * 8;
            if (IMAGE_BYTES.addAndGet(bytes) > MAX_IMAGE_BYTES) {
                IMAGE_BYTES.addAndGet(-bytes);
                bytes = 0;
                throw new IOException("Particle images exceed the memory limit");
            }
            final long reserved = bytes;
            Minecraft.getInstance().execute(() -> {
                if (generation != GENERATION.get()) {
                    IMAGE_BYTES.addAndGet(-reserved);
                    result.completeExceptionally(new IOException("Particle resource load was cancelled"));
                    return;
                }
                final Identifier texture = Identifier.fromNamespaceAndPath("viafabricplus-bedrock", "particles/" + textureSequence++);
                try {
                    register(texture, image);
                    final var layer = effect.material.equals("particles_blend") ? SingleQuadParticle.Layer.TRANSLUCENT : SingleQuadParticle.Layer.OPAQUE;
                    final var setup = RenderSetup.builder(layer.pipeline()).withTexture("Sampler0", texture).useLightmap();
                    if (layer.translucent()) setup.sortOnUpload().setOitPipelines(layer.oitPipelineSet());
                    final var type = MixinBedrockParticleRenderType.viaFabricPlusBedrock$create("bedrock_particle", setup.createRenderSetup());
                    result.complete(new Loaded(effect, texture, type, reserved));
                } catch (RuntimeException invalid) {
                    Minecraft.getInstance().getTextureManager().release(texture);
                    IMAGE_BYTES.addAndGet(-reserved);
                    result.completeExceptionally(invalid);
                }
            });
        } catch (Exception invalid) {
            if (bytes != 0) IMAGE_BYTES.addAndGet(-bytes);
            result.completeExceptionally(invalid);
            ViaFabricPlusBedrock.impl().logger().warn("Could not load Bedrock particle {}", key.event, invalid);
        }
    }

    /** Releases textures and invalidates resource work before account or world state changes. */
    public static void stop() {
        GENERATION.incrementAndGet();
        final Minecraft minecraft = Minecraft.getInstance();
        final Runnable clear = () -> {
            for (final var future : ASSETS.values()) {
                if (future.isCompletedExceptionally() || future.isCancelled()) continue;
                final var loaded = future.getNow(null);
                if (loaded != null) {
                    minecraft.getTextureManager().release(loaded.texture);
                    IMAGE_BYTES.addAndGet(-loaded.bytes);
                }
            }
            ASSETS.clear();
            EMITTERS.clear();
            previousClock = Double.NaN;
            level = null;
        };
        if (minecraft.isSameThread()) clear.run(); else minecraft.execute(clear);
    }

    public static void extract(final ParticlesRenderState state, final Frustum frustum, final Camera camera, final float partialTick) {
        final Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null) return;
        if (level != null && level != minecraft.level) { stop(); return; }
        level = minecraft.level;
        final double clock = level.getGameTime() + Math.clamp(partialTick, 0, 1);
        final long elapsed = Double.isNaN(previousClock) || clock < previousClock || minecraft.isPaused()
                ? 0 : Math.round((clock - previousClock) * 50_000_000D);
        previousClock = clock;
        final List<Quad> quads = new ArrayList<>();
        final Map<BlockPos, List<BedrockParticleCollision.Box>> collisionBoxes = new HashMap<>();
        final BedrockParticleCollision.Terrain terrain = (x, y, z) -> {
            final BlockPos cell = new BlockPos(x, y, z);
            final var cached = collisionBoxes.get(cell);
            if (cached != null) return cached;
            final List<BedrockParticleCollision.Box> boxes = new ArrayList<>();
            for (final var shape : level.getBlockCollisions(null, new AABB(x, y, z, x + 1D, y + 1D, z + 1D)))
                for (final AABB box : shape.toAabbs())
                    boxes.add(new BedrockParticleCollision.Box((float) box.minX, (float) box.minY, (float) box.minZ,
                            (float) box.maxX, (float) box.maxY, (float) box.maxZ));
            final var result = List.copyOf(boxes);
            if (collisionBoxes.size() < 4096) collisionBoxes.put(cell, result);
            return result;
        };
        int population = EMITTERS.stream().mapToInt(playing -> playing.emitter.size()).sum();
        for (final var iterator = EMITTERS.iterator(); iterator.hasNext();) {
            final Playing playing = iterator.next();
            final Vec3 origin = playing.origin.get();
            if (!valid(origin)) { population -= playing.emitter.size(); iterator.remove(); continue; }
            final int before = playing.emitter.size();
            playing.emitter.advance(elapsed, MAX_PARTICLES - population, origin, playing.bounds.get(), terrain);
            population += playing.emitter.size() - before;
            if (!playing.emitter.alive()) { iterator.remove(); continue; }
            for (final var visual : playing.emitter.visuals()) {
                final Vec3 position = visual.origin().add(visual.position().x, visual.position().y, visual.position().z);
                final double radius = Math.hypot(visual.width(), visual.height());
                if (!valid(position) || !Float.isFinite(visual.u0()) || !Float.isFinite(visual.v0())
                        || !Float.isFinite(visual.u1()) || !Float.isFinite(visual.v1()) || radius <= 0 || radius > 32768
                        || !frustum.isVisible(new AABB(position.x-radius, position.y-radius, position.z-radius,
                        position.x+radius, position.y+radius, position.z+radius))) continue;
                final Vec3 relative = position.subtract(camera.position());
                final Quaternionf rotation = new Quaternionf(camera.rotation());
                if (visual.mode().equals("lookat_xyz")) {
                    final Vector3f forward = new Vector3f((float) -relative.x, (float) -relative.y, (float) -relative.z);
                    if (forward.lengthSquared() > 0) {
                        forward.negate().normalize();
                        final Vector3f up = Math.abs(forward.y) > .999F ? new Vector3f(0, 0, 1) : new Vector3f(0, 1, 0);
                        rotation.identity().lookAlong(forward, up).conjugate();
                    }
                }
                rotation.rotateZ((float) Math.toRadians(visual.rotation()));
                final int light = playing.loaded.effect.lighting
                        ? LightCoordsUtil.getLightCoords(level, BlockPos.containing(position)) : LightCoordsUtil.FULL_BRIGHT;
                quads.add(new Quad(playing.loaded.type, (float) relative.x, (float) relative.y, (float) relative.z,
                        rotation, visual.width(), visual.height(), visual.u0(), visual.v0(), visual.u1(), visual.v1(), visual.color(), light));
            }
        }
        if (!quads.isEmpty()) {
            final List<Quad> snapshot = List.copyOf(quads);
            final ParticleGroupRenderState frame = (collector, _) -> {
                final PoseStack poses = new PoseStack();
                for (final Quad quad : snapshot)
                    collector.submitCustomGeometry(poses, quad.type, (_, vertices) -> {
                        final float[] x = {1, 1, -1, -1}, y = {-1, 1, 1, -1};
                        final float[] u = {quad.u1, quad.u1, quad.u0, quad.u0}, v = {quad.v1, quad.v0, quad.v0, quad.v1};
                        for (int index = 0; index < 4; index++) {
                            final var point = new Vector3f(x[index] * quad.width, y[index] * quad.height, 0).rotate(quad.rotation);
                            vertices.addVertex(point.x + quad.x, point.y + quad.y, point.z + quad.z)
                                    .setUv(u[index], v[index]).setColor(quad.color).setLight(quad.light);
                        }
                    });
            };
            state.add(frame);
        }
    }

    private static boolean valid(final Vec3 position) {
        return position != null && Double.isFinite(position.x) && Double.isFinite(position.y) && Double.isFinite(position.z);
    }

    private static void register(final Identifier texture, final BufferedImage image) {
        final NativeImage pixels = new NativeImage(image.getWidth(), image.getHeight(), false);
        try {
            for (int y = 0; y < image.getHeight(); y++) for (int x = 0; x < image.getWidth(); x++) {
                final int argb = image.getRGB(x, y);
                pixels.setPixelABGR(x, y, (argb & 0xFF00FF00) | (argb & 255) << 16 | (argb >>> 16 & 255));
            }
            Minecraft.getInstance().getTextureManager().register(texture, new DynamicTexture(texture::toString, pixels));
        } catch (RuntimeException invalid) { pixels.close(); throw invalid; }
    }

    private record Key(BedrockResourceLibrary resources, String event) {}
    private record Loaded(BedrockParticleEffect effect, Identifier texture, RenderType type, long bytes) {}
    private record Playing(Loaded loaded, BedrockParticleEffect.Emitter emitter, Supplier<Vec3> origin, Supplier<AABB> bounds) {}
    private record Quad(RenderType type, float x, float y, float z, Quaternionf rotation, float width, float height,
                        float u0, float v0, float u1, float v1, int color, int light) {}
}
