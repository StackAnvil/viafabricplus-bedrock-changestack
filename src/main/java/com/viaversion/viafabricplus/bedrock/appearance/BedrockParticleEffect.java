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

package com.viaversion.viafabricplus.bedrock.appearance;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;
import net.pistonmaster.cubeconverter.molang.parser.ParseException;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.IntSupplier;
import java.util.random.RandomGenerator;

/** Parsed emitter components with independent Molang state for each emitted particle. */
final class BedrockParticleEffect {
    private static final Set<String> COMPONENTS = Set.of(
            "minecraft:emitter_initialization", "minecraft:emitter_lifetime_events", "minecraft:emitter_lifetime_once",
            "minecraft:emitter_lifetime_looping", "minecraft:emitter_lifetime_expression",
            "minecraft:emitter_rate_instant", "minecraft:emitter_rate_steady", "minecraft:emitter_rate_manual",
            "minecraft:emitter_local_space",
            "minecraft:emitter_shape_point", "minecraft:emitter_shape_custom",
            "minecraft:emitter_shape_box", "minecraft:emitter_shape_sphere",
            "minecraft:emitter_shape_disc", "minecraft:emitter_shape_entity_aabb",
            "minecraft:particle_initialization", "minecraft:particle_initial_speed",
            "minecraft:particle_initial_spin", "minecraft:particle_lifetime_expression", "minecraft:particle_lifetime_events",
            "minecraft:particle_motion_dynamic", "minecraft:particle_motion_parametric", "minecraft:particle_motion_collision",
            "minecraft:particle_appearance_billboard", "minecraft:particle_appearance_tinting",
            "minecraft:particle_appearance_lighting", "minecraft:particle_expire_if_in_blocks", "minecraft:particle_expire_if_not_in_blocks");
    final String identifier, texture, material;
    final boolean lighting;
    private final BedrockMolang.Program creation, update, particleCreation, particleUpdate, particleRender;
    private final BedrockMolang.Program lifetime, expiration;
    private final List<Rate> rates;
    private final BedrockParticleLifetime emitterLifetime;
    private final BedrockMolang.Program rotation, rotationRate;
    private final BedrockParticleShape shape;
    private final InitialSpeed speed;
    private final Motion motion;
    private final BedrockParticleCollision collision;
    private final BedrockParticleBlocks blocks;
    private final ParametricMotion parametric;
    private final Billboard billboard;
    private final Tint tint;
    private final BedrockParticleSpace space;
    private final BedrockParticleCurves curves;
    private final BedrockParticleEvents events;
    private final BedrockParticleLifetimeEvents particleEvents;
    private final BedrockEmitterEvents emitterEvents;

    private BedrockParticleEffect(final JsonObject definition) throws IOException {
        this.events = BedrockParticleEvents.read(definition.get("events"));
        this.curves = BedrockParticleCurves.read(definition.get("curves"));
        final JsonObject description = definition.getAsJsonObject("description");
        this.identifier = description.get("identifier").getAsString();
        final JsonObject render = description.getAsJsonObject("basic_render_parameters");
        this.texture = render.get("texture").getAsString();
        BedrockBuiltinAssets.validPath(this.texture);
        this.material = render.get("material").getAsString();
        final JsonObject components = definition.getAsJsonObject("components");
        if (components == null || components.size() > 64) throw new IOException("Invalid particle components");
        for (final String component : components.keySet())
            if (!COMPONENTS.contains(component)) throw new IOException("Unsupported particle component: " + component);
        this.blocks = BedrockParticleBlocks.read(components);
        final List<Rate> rates = new ArrayList<>();
        for (final var component : components.entrySet()) {
            final RateKind kind = switch (component.getKey()) {
                case "minecraft:emitter_rate_instant" -> RateKind.INSTANT;
                case "minecraft:emitter_rate_steady" -> RateKind.STEADY;
                case "minecraft:emitter_rate_manual" -> RateKind.MANUAL;
                default -> null;
            };
            if (kind == null) continue;
            final JsonObject rate = component.getValue().getAsJsonObject();
            rates.add(new Rate(kind, switch (kind) {
                case INSTANT -> program(rate, "num_particles", 10);
                case STEADY -> program(rate, "spawn_rate", 1);
                case MANUAL -> program(rate, "max_particles", 50);
            }, kind == RateKind.STEADY ? program(rate, "max_particles", 50) : null));
        }
        this.rates = List.copyOf(rates);
        this.particleEvents = BedrockParticleLifetimeEvents.read(object(components, "particle_lifetime_events"));
        this.emitterEvents = BedrockEmitterEvents.read(object(components, "emitter_lifetime_events"));
        final JsonObject emitterInit = object(components, "emitter_initialization");
        this.creation = program(emitterInit, "creation_expression", 0);
        this.update = program(emitterInit, "per_update_expression", 0);
        final JsonObject particleInit = object(components, "particle_initialization");
        this.particleCreation = program(particleInit, "creation_expression", 0);
        this.particleUpdate = program(particleInit, "per_update_expression", 0);
        this.particleRender = program(particleInit, "per_render_expression", 0);
        this.emitterLifetime = BedrockParticleLifetime.read(components);
        this.space = BedrockParticleSpace.read(components);
        this.shape = BedrockParticleShape.read(components);
        final JsonElement speed = components.get("minecraft:particle_initial_speed");
        this.speed = InitialSpeed.read(speed);
        final JsonObject life = object(components, "particle_lifetime_expression");
        this.lifetime = program(life, "max_lifetime", 1);
        this.expiration = program(life, "expiration_expression", 0);
        final JsonObject spin = object(components, "particle_initial_spin");
        this.rotation = program(spin, "rotation", 0);
        this.rotationRate = program(spin, "rotation_rate", 0);
        this.motion = components.has("minecraft:particle_motion_dynamic")
                ? Motion.read(object(components, "particle_motion_dynamic")) : null;
        this.collision = components.has("minecraft:particle_motion_collision")
                ? BedrockParticleCollision.read(object(components, "particle_motion_collision")) : null;
        final JsonObject parameter = components.getAsJsonObject("minecraft:particle_motion_parametric");
        this.parametric = parameter == null ? null : ParametricMotion.read(parameter);
        this.billboard = Billboard.read(object(components, "particle_appearance_billboard"));
        if (!Set.of("particles_alpha", "particles_blend", "particles_opaque", "particles_add").contains(this.material))
            throw new IOException("Unsupported particle material: " + this.material);
        this.tint = Tint.read(object(components, "particle_appearance_tinting").get("color"));
        this.lighting = components.has("minecraft:particle_appearance_lighting");
    }

    static BedrockParticleEffect read(final JsonObject document) throws IOException {
        try { return new BedrockParticleEffect(document.getAsJsonObject("particle_effect")); }
        catch (RuntimeException invalid) { throw new IOException("Invalid particle effect", invalid); }
    }


    boolean renderable() { return this.billboard.hasArea(); }

    List<String> diagnostics() { return this.billboard.diagnostics; }

    Set<String> childEffects() { return this.events.effects(); }

    Emitter emitter(final BedrockMolang environment, final RandomGenerator random, final Vec3 origin) {
        return this.emitter(environment, random, BedrockParticleAttachment.Matrix.translation(origin));
    }

    Emitter emitter(final BedrockMolang environment, final RandomGenerator random, final BedrockParticleAttachment.Matrix transform) {
        return this.emitter(environment, random, transform, null);
    }

    Emitter emitter(final BedrockMolang environment, final RandomGenerator random,
                    final BedrockParticleAttachment.Matrix transform, final BedrockParticleBlocks.World world) {
        return this.emitter(environment, random, transform, world, Map.of());
    }

    Emitter emitter(final BedrockMolang environment, final RandomGenerator random,
                    final BedrockParticleAttachment.Matrix transform, final BedrockParticleBlocks.World world,
                    final Map<String, Object> countQueries) {
        if (blocks.required() && world == null) throw new IllegalArgumentException("Particle effect requires Bedrock block access");
        return new Emitter(environment, random, transform, world, countQueries);
    }

    final class Emitter {
        private final BedrockMolang environment;
        private final RandomGenerator random;
        private final Map<String, Object> countQueries;
        private final BedrockParticleBlocks.World world;
        private final List<Particle> particles = new ArrayList<>();
        // Particles whose lifetime is at most 150 ms. A particle's lifetime never changes, so rendering reads this count
        // each frame instead of scanning the population.
        private int shortLivedParticles;
        private Consumer<BedrockParticleEvents.Action> dispatcher = _ -> {};
        private final List<String> eventLogs = new ArrayList<>();
        private final int[] eventBudget = {1024};
        private final BedrockParticleLifetime.Clock clock;
        private final Vec3 baseOrigin;
        private final BedrockParticleAttachment.Matrix baseMatrix;
        private final Vector3f currentOrigin = new Vector3f(), previousOrigin = new Vector3f(), inheritedVelocity = new Vector3f();
        private BedrockParticleAttachment.Matrix renderMatrix;
        private boolean firstUpdate = true, hadAttachment, absolute, attached, contextValid = true;
        private float remainder, cachedRate, distance, clockAge, clockDelta;
        private int maximum, emitted;

        private Emitter(final BedrockMolang environment, final RandomGenerator random, final BedrockParticleAttachment.Matrix transform,
                        final BedrockParticleBlocks.World world, final Map<String, Object> countQueries) {
            this.world = world;
            this.countQueries = Map.copyOf(countQueries);
            environment.resetQueries(BedrockParticleQueries.sample(null, new Vector3f(), Vec3.ZERO));
            this.environment = environment;
            this.random = random;
            this.baseOrigin = transform.origin();
            this.baseMatrix = transform;
            this.renderMatrix = this.baseMatrix;
            this.clock = emitterLifetime.clock(environment);
            this.restart();
            environment.addQueries(this.countQueries);
        }

        private void restart() {
            this.maximum = this.manualLimit();
            this.emitted = 0;
            randomVariables(this.environment, this.random);
            this.environment.evaluate(creation, 0);
        }

        boolean alive() { return !this.clock.expired() || !this.particles.isEmpty(); }
        void expire() { this.clock.expire(() -> this.emitterEvent(emitterEvents.lifetime().expiration())); }
        int size() { return this.particles.size(); }
        void dispatcher(final Consumer<BedrockParticleEvents.Action> dispatcher) { this.dispatcher = Objects.requireNonNull(dispatcher); }
        Vec3 baseOrigin() { return this.baseOrigin; }

        void advance(final long nanos, final int available, final BedrockParticleAttachment attachment,
                     final BedrockParticleCollision.Terrain terrain) {
            this.advance(nanos, () -> available, attachment, terrain);
        }

        void advance(final long nanos, final IntSupplier available, final BedrockParticleAttachment attachment,
                     final BedrockParticleCollision.Terrain terrain) {
            this.eventBudget[0] = 1024;
            for (final Particle particle : this.particles) particle.snapshotMotion();
            this.attached = attachment != null;
            this.contextValid = attachment == null ? !this.hadAttachment : attachment.hasActor();
            if (!this.contextValid && this.clock.expired() && space.position()) this.clearParticles();
            if (attachment != null && !this.hadAttachment) this.absolute = !space.position();
            this.hadAttachment |= attachment != null;
            final var frame = this.clock.advance(nanos, attachment != null, this.contextValid, this.environment,
                    () -> this.environment.evaluate(update, 0), this::restart, () -> {
                        this.emitterEvent(emitterEvents.lifetime().expiration());
                        if (!this.contextValid && space.position()) this.clearParticles();
                    });
            final float seconds = (float) frame.nanos() / 1_000_000_000F;
            this.clockAge = frame.age();
            this.clockDelta = seconds;
            final int requested = frame.emitting() ? this.automaticRequests(seconds) : 0;
            final int room = Math.min(Math.max(0, available.getAsInt()), this.maximum - this.particles.size());
            for (int index = 0; index < Math.min(requested, room); index++) {
                if (available.getAsInt() <= 0) break;
                final Particle particle = new Particle(this.environment, this.random, attachment, this.inheritedVelocity, new Vector3f(), new Vector3f());
                this.addParticle(particle);
                this.event(particleEvents.creation(), particle);
                this.emitted++;
            }
            // Births inherit the previous update's velocity, before this frame samples actor displacement.
            final var matrix = attachment == null ? BedrockParticleAttachment.Matrix.IDENTITY
                    : !space.position() && !space.rotation() && !space.velocity() ? attachment.matrix(true, true)
                    : attachment.matrix(space.position(), space.rotation());
            this.currentOrigin.set((float) this.baseOrigin.x, (float) this.baseOrigin.y, (float) this.baseOrigin.z);
            matrix.position(this.currentOrigin);
            final float previousDistance = this.distance;
            if (!this.firstUpdate) {
                final float x = this.currentOrigin.x - this.previousOrigin.x;
                final float y = this.currentOrigin.y - this.previousOrigin.y;
                final float z = this.currentOrigin.z - this.previousOrigin.z;
                this.distance += (float) Math.sqrt((y * y + x * x) + z * z);
            }
            if (seconds > Math.ulp(1F)) {
                if (this.firstUpdate) this.inheritedVelocity.zero();
                else this.inheritedVelocity.set(this.currentOrigin).sub(this.previousOrigin).mul(1F / seconds);
            }
            this.previousOrigin.set(this.currentOrigin);
            this.firstUpdate = false;
            this.renderMatrix = attachment != null && (space.position() || space.rotation())
                    ? attachment.matrix(space.position(), space.rotation()).multiply(this.baseMatrix) : this.baseMatrix;
            final var collisionOrigin = this.absolute ? Vec3.ZERO
                    : new Vec3(this.currentOrigin.x, this.currentOrigin.y, this.currentOrigin.z);
            if (frame.first()) this.emitterEvent(emitterEvents.lifetime().creation());
            if (frame.emitting() && !this.clock.expired()) {
                emitterEvents.lifetime().advance(frame.previous(), frame.current(), this::emitterEvent);
                emitterEvents.travel(previousDistance, this.distance, this.clock.expired(), this::emitterEvent);
            }
            // Native emits against the existing population, then updates newborns in this frame.
            this.environment.variable(BedrockMolang.EMITTER_AGE, frame.age());
            this.environment.variable(BedrockMolang.EMITTER_LIFETIME, frame.lifetime());
            for (int index = 0; index < this.particles.size();) {
                final Particle particle = this.particles.get(index);
                final boolean alive = particle.advance(frame.nanos(), collisionOrigin, terrain,
                        this.world, this.baseOrigin, names -> this.event(names, particle),
                        velocity -> this.eventPoint(particle.position, velocity).velocity(),
                        contact -> this.event(contact.names(), particle.environment, contact.transform(), contact.velocity()));
                if (alive) index++;
                else {
                    this.event(particleEvents.expiration(), particle);
                    if (particle.shortLived()) this.shortLivedParticles--;
                    final Particle last = this.particles.removeLast();
                    if (index < this.particles.size()) this.particles.set(index, last);
                }
            }
            this.restoreClock();
        }

        /** Particles bind their clocks into the emitter's runtime, so emitter expressions get the emitter's back. */
        private void restoreClock() {
            this.environment.clock(this.clockAge, this.clockAge, this.clockDelta);
        }

        void initialize(final BedrockMolang.Program expression) {
            if (this.contextValid) this.environment.evaluate(expression, 0);
        }

        void queryContext(final BedrockParticleAttachment attachment, final Vec3 camera) {
            this.contextValid = attachment == null ? !this.hadAttachment : attachment.hasActor();
            this.environment.queries(BedrockQueryLayer.of(BedrockParticleQueries.sample(attachment, this.previousOrigin, camera), this.countQueries));
        }

        private int automaticRequests(final float seconds) {
            int requested = 0;
            // Native components share emitter capacity and rate state, and sum requests in resource order.
            for (final Rate rate : rates) {
                switch (rate.kind) {
                    case INSTANT -> {
                        if (this.emitted == 0) {
                            requested += boundedCount(this.environment.evaluate(rate.expression, 10), 1000);
                            this.maximum = 1000;
                        }
                    }
                    case STEADY -> {
                        if (this.maximum == 0) {
                            this.maximum = boundedCount(this.environment.evaluate(rate.capacity, 50), 1000);
                            this.cachedRate = Math.max(0, this.environment.evaluate(rate.expression, 1));
                        }
                        this.remainder += seconds;
                        final float interval = 1F / this.cachedRate;
                        if (this.remainder >= interval) {
                            requested += boundedCount((float) Math.floor(this.remainder / interval), 1000);
                            this.remainder %= interval;
                            this.cachedRate = Math.max(0, this.environment.evaluate(rate.expression, 1));
                        }
                    }
                    case MANUAL -> { }
                }
            }
            return requested;
        }

        private int manualLimit() {
            int limit = 0;
            for (final Rate rate : rates)
                if (rate.kind == RateKind.MANUAL)
                    limit = Math.max(limit, manualCapacity(this.environment.evaluate(rate.expression, 50)));
            return limit;
        }

        boolean emit(final Vector3f position, final Vector3f velocity, final int available) {
            if (this.clock.expired() || available <= 0 || !position.isFinite() || !velocity.isFinite()) return false;
            if (this.particles.size() >= this.manualLimit()) return false;
            final Particle particle = new Particle(this.environment, this.random, null, new Vector3f(), position, velocity);
            this.addParticle(particle);
            this.event(particleEvents.creation(), particle);
            this.emitted++;
            return true;
        }

        private void emitterEvent(final List<String> names) {
            this.event(names, this.environment,
                    BedrockParticleAttachment.Matrix.translation(new Vec3(this.currentOrigin.x, this.currentOrigin.y, this.currentOrigin.z)),
                    this.inheritedVelocity);
        }

        private BedrockParticleSpace.EventPoint eventPoint(final Vector3f position, final Vector3f velocity) {
            final Vector3f origin = this.attached ? this.currentOrigin
                    : new Vector3f((float) this.baseOrigin.x, (float) this.baseOrigin.y, (float) this.baseOrigin.z);
            return space.event(this.attached, position, velocity, origin, this.inheritedVelocity);
        }

        private void event(final List<String> names, final Particle particle) {
            final var point = this.eventPoint(particle.position, particle.velocity);
            this.event(names, particle.environment,
                    BedrockParticleAttachment.Matrix.translation(new Vec3(point.position().x, point.position().y, point.position().z)),
                    point.velocity());
        }

        private void event(final List<String> names, final BedrockMolang environment,
                           final BedrockParticleAttachment.Matrix transform, final Vector3f velocity) {
            events.run(names, environment, this.random, transform, velocity,
                    this.dispatcher,
                    message -> { if (this.eventLogs.size() < 64) this.eventLogs.add(message); }, this.eventBudget);
        }

        List<String> drainLogs() {
            final var result = List.copyOf(this.eventLogs);
            this.eventLogs.clear();
            return result;
        }

        boolean shortLived() {
            return this.shortLivedParticles > 0;
        }

        private void addParticle(final Particle particle) {
            this.particles.add(particle);
            if (particle.shortLived()) this.shortLivedParticles++;
        }

        private void clearParticles() {
            this.particles.clear();
            this.shortLivedParticles = 0;
        }

        List<Visual> visuals(final BedrockParticleInterpolation.Frame frame) {
            if (!this.contextValid && space.position()) return List.of();
            for (final Particle particle : this.particles) particle.prepare(frame.refresh());
            if (frame.force()) for (final Particle particle : this.particles) particle.prepare(true);
            this.restoreClock();
            if (!frame.visible()) return List.of();
            final List<Visual> result = new ArrayList<>();
            for (final Particle particle : this.particles) result.add(particle.visual(this.renderMatrix, frame));
            return List.copyOf(result);
        }
    }

    private final class Particle {
        private final BedrockMolang environment;
        private final Vector3f position, velocity, facing;
        private final long duration;
        // Native particles keep their four random values and clocks in the particle (1.26.60.5 0x146b49c00 reads
        // them at +0xb8 to +0xd0) and write them into the emitter's variables before each evaluation.
        private final float random1, random2, random3, random4;
        private long age;
        private float delta, rotation, rotationRate, previousRotation;
        private final Vector3f previousPosition = new Vector3f(), previousFacing = new Vector3f();
        private boolean hadDynamics;
        private View appearance, previousAppearance;
        private BedrockMolangColor color, previousColor;

        private Particle(final BedrockMolang environment, final RandomGenerator random, final BedrockParticleAttachment attachment,
                         final Vector3f inheritedVelocity, final Vector3f offset, final Vector3f initialVelocity) {
            this.environment = environment;
            this.random1 = random.nextFloat();
            this.random2 = random.nextFloat();
            this.random3 = random.nextFloat();
            this.random4 = random.nextFloat();
            this.bind(0, 0);
            final var sample = shape.sample(environment, random, attachment == null ? null : attachment.bounds());
            this.position = sample.position().add(offset);
            this.velocity = speed.sample(environment, sample.direction()).add(initialVelocity);
            this.facing = new Vector3f(this.velocity);
            if (this.facing.lengthSquared() > 0) this.facing.normalize();
            space.birth(attachment == null ? null : attachment.matrix(!space.position(), !space.rotation()),
                    attachment != null && attachment.hasLocator(!space.position()), this.position, this.velocity, this.facing,
                    () -> environment.evaluate(particleCreation, 0), inheritedVelocity);
            this.duration = BedrockParticleLifetime.duration(environment.evaluate(lifetime, 1));
            environment.variable(BedrockMolang.PARTICLE_LIFETIME, (float) this.duration / 1_000_000_000F);
            this.rotation = environment.evaluate(BedrockParticleEffect.this.rotation, 0);
            this.rotationRate = environment.evaluate(BedrockParticleEffect.this.rotationRate, 0);
        }

        private boolean shortLived() {
            return this.duration > 0 && this.duration < 150_000_001;
        }

        private void snapshotMotion() {
            if (this.hadDynamics) {
                this.previousPosition.set(this.position);
                this.previousRotation = this.rotation;
                this.previousFacing.set(this.facing);
            }
        }

        private boolean advance(final long nanos, final Vec3 collisionOrigin, final BedrockParticleCollision.Terrain terrain,
                                final BedrockParticleBlocks.World world, final Vec3 blockOrigin,
                                final Consumer<List<String>> event,
                                final Function<Vector3f, Vector3f> eventVelocity,
                                final Consumer<BedrockParticleCollision.Contact> contactEvent) {
            final float seconds = (float) nanos / 1_000_000_000F;
            final long previousAge = this.age;
            this.delta = seconds;
            this.context();
            this.environment.evaluate(particleUpdate, 0);
            final Vector3f previous = collision == null ? null : new Vector3f(this.position);
            if (motion != null) {
                motion.advance(this.position, this.velocity, nanos, this.environment);
                final var spin = motion.spin(this.rotation, this.rotationRate, nanos, this.environment);
                this.rotation = spin.angle;
                this.rotationRate = spin.speed;
            }
            if (parametric != null) this.rotation = parametric.advance(this.position, this.velocity, this.rotation, this.environment);
            if (!this.position.isFinite() || !this.velocity.isFinite()) return false;
            if (collision != null) {
                for (int axis = 0; axis < 3; axis++)
                    if (Math.abs(this.position.get(axis)) > 30_000_000 || Math.abs(previous.get(axis)) > 30_000_000) return false;
                final boolean contact = collision.collide(previous, this.position, this.velocity, nanos, this.environment, collisionOrigin, terrain, this.duration, eventVelocity, contactEvent);
                if (contact && collision.expireOnContact() && this.duration > 0) return false;
            }
            if (!this.hadDynamics) {
                this.hadDynamics = true;
                this.snapshotMotion();
            }
            this.age += nanos;
            particleEvents.advance(previousAge, this.age, event);
            // Expiration expressions retain the context sampled before motion and age advancement.
            return previousAge < this.duration && !blocks.expires(this.position, blockOrigin, world)
                    && this.environment.evaluate(expiration, 0) == 0;
        }

        private float seconds() {
            final float age = (float) this.age / 1_000_000_000F;
            final float lifetime = (float) this.duration / 1_000_000_000F;
            return lifetime < age ? lifetime : age <= 0 ? 0 : age;
        }

        private void context() {
            final float seconds = this.seconds();
            this.bind(seconds, (float) this.duration / 1_000_000_000F);
            this.environment.clock(seconds, seconds, this.delta);
        }

        /** Writes this particle's clocks and random values into the emitter's variables, as native does per particle. */
        private void bind(final float age, final float lifetime) {
            this.environment.variable(BedrockMolang.PARTICLE_AGE, age);
            this.environment.variable(BedrockMolang.PARTICLE_LIFETIME, lifetime);
            this.environment.variable(BedrockMolang.PARTICLE_RANDOM_1, this.random1);
            this.environment.variable(BedrockMolang.PARTICLE_RANDOM_2, this.random2);
            this.environment.variable(BedrockMolang.PARTICLE_RANDOM_3, this.random3);
            this.environment.variable(BedrockMolang.PARTICLE_RANDOM_4, this.random4);
        }

        private void prepare(final boolean refresh) {
            if (!refresh && this.appearance != null) return;
            this.previousAppearance = this.appearance;
            this.previousColor = this.color;
            this.context();
            curves.apply(this.environment);
            this.environment.evaluate(particleRender, 0);
            this.appearance = billboard.sample(this.environment, this.seconds(), (float) this.duration / 1_000_000_000F, this.velocity, this.facing);
            this.color = tint.sample(this.environment);
            if (this.previousAppearance == null) {
                this.previousAppearance = this.appearance;
                this.previousColor = this.color;
            }
        }

        private Visual visual(final BedrockParticleAttachment.Matrix matrix, final BedrockParticleInterpolation.Frame frame) {
            final var view = this.appearance;
            final float alpha = frame.appearanceAlpha();
            final int packed = channel(this.previousColor.a(), this.color.a(), alpha) << 24
                    | channel(this.previousColor.r(), this.color.r(), alpha) << 16
                    | channel(this.previousColor.g(), this.color.g(), alpha) << 8
                    | channel(this.previousColor.b(), this.color.b(), alpha);
            final Vector3f position = this.hadDynamics
                    ? BedrockParticleInterpolation.position(this.previousPosition, this.position, frame.motionAlpha())
                    : new Vector3f(this.position);
            return new Visual(matrix.position(position),
                    BedrockParticleInterpolation.blend(this.previousAppearance.width, view.width, alpha),
                    BedrockParticleInterpolation.blend(this.previousAppearance.height, view.height, alpha),
                    this.hadDynamics ? BedrockParticleInterpolation.blend(this.previousRotation, this.rotation, frame.motionAlpha()) : this.rotation,
                    view.u0, view.v0, view.u1, view.v1, packed, billboard.mode,
                    BedrockParticleFacing.direction(matrix, this.hadDynamics
                            ? BedrockParticleInterpolation.position(this.previousFacing, this.facing, frame.motionAlpha()) : this.facing), matrix);
        }

        private static int channel(final float previous, final float current, final float alpha) {
            return (int) (Math.clamp(BedrockParticleInterpolation.blend(previous, current, alpha), 0, 1) * 255);
        }
    }

    record Visual(Vector3f position, float width, float height, float rotation,
                  float u0, float v0, float u1, float v1, int color, BedrockParticleFacing.Mode mode, Vector3f direction, BedrockParticleAttachment.Matrix matrix) {}

    /** Native optional overrides run after dynamic motion and preserve fields absent from the component. */
    record ParametricMotion(List<BedrockMolang.Program> position, List<BedrockMolang.Program> direction, BedrockMolang.Program rotation) {
        static ParametricMotion read(final JsonObject value) throws IOException {
            return new ParametricMotion(value.has("relative_position") ? vector(value.get("relative_position"), 3, 0) : null,
                    value.has("direction") ? vector(value.get("direction"), 3, 0) : null,
                    value.has("rotation") ? program(value, "rotation", 0) : null);
        }

        float advance(final Vector3f position, final Vector3f velocity, final float angle, final BedrockMolang environment) {
            if (this.position != null) position.set(evaluated(this.position, environment));
            if (this.direction != null) {
                final Vector3f direction = evaluated(this.direction, environment);
                final float speed = velocity.length();
                if (speed >= Math.ulp(1F)) {
                    final float length = direction.length();
                    if (length < 0.0001F) direction.zero();
                    else direction.div(length);
                    direction.mul(speed);
                }
                velocity.set(direction);
            }
            return this.rotation == null ? angle : environment.evaluate(this.rotation, 0);
        }
    }

    record InitialSpeed(List<BedrockMolang.Program> values, boolean vector) {
        static InitialSpeed read(final JsonElement value) throws IOException {
            if (value != null && value.isJsonArray()) return new InitialSpeed(BedrockParticleEffect.vector(value, 3, 0), true);
            final var scalar = BedrockMolang.Program.parse(value, 0);
            return new InitialSpeed(List.of(scalar, scalar, scalar), false);
        }

        Vector3f sample(final BedrockMolang environment, final Vector3f direction) {
            // Native scalar expressions run once per axis, before direction normalization.
            final Vector3f speed = evaluated(this.values, environment);
            return this.vector ? speed : BedrockParticleShape.normalize(direction).mul(speed);
        }
    }

    record Motion(List<BedrockMolang.Program> acceleration, BedrockMolang.Program drag,
                  BedrockMolang.Program angularAcceleration, BedrockMolang.Program angularDrag) {
        static Motion read(final JsonObject value) throws IOException {
            return new Motion(vector(value.get("linear_acceleration"), 3, 0),
                    program(value, "linear_drag_coefficient", 0), program(value, "rotation_acceleration", 0),
                    program(value, "rotation_drag_coefficient", 0));
        }

        void advance(final Vector3f position, final Vector3f velocity, final long nanos, final BedrockMolang environment) {
            final float seconds = (float) nanos / 1_000_000_000F;
            final float drag = environment.evaluate(this.drag, 0);
            final Vector3f acceleration = evaluated(this.acceleration, environment);
            velocity.set(nextVelocity(velocity.x, acceleration.x, drag, seconds),
                    nextVelocity(velocity.y, acceleration.y, drag, seconds),
                    nextVelocity(velocity.z, acceleration.z, drag, seconds));
            position.add(velocity.x * seconds, velocity.y * seconds, velocity.z * seconds);
        }

        Spin spin(final float angle, final float speed, final long nanos, final BedrockMolang environment) {
            final float seconds = (float) nanos / 1_000_000_000F;
            final float next = (environment.evaluate(this.angularAcceleration, 0)
                    - environment.evaluate(this.angularDrag, 0) * speed) * seconds + speed;
            return new Spin(angle + next * seconds, next);
        }

        static float nextVelocity(final float velocity, final float acceleration, final float drag, final float seconds) {
            if (Math.abs(drag) <= Math.ulp(1F)) return acceleration * seconds + velocity;
            final float exponential = (float) Math.exp(seconds * drag);
            if (exponential >= Float.MAX_VALUE) return 0;
            final float terminal = acceleration * (1F / drag);
            return (terminal * exponential + (velocity - terminal)) * (1F / exponential);
        }
    }

    record Spin(float angle, float speed) {}

    record Billboard(List<BedrockMolang.Program> size, List<BedrockMolang.Program> uv,
                     List<BedrockMolang.Program> uvSize, float inverseWidth, float inverseHeight,
                     Flipbook flipbook, BedrockParticleFacing.Mode mode, Direction direction, List<String> diagnostics) {
        boolean hasArea() {
            // A constant nonpositive dimension stays zero after native size clamping.
            // Expressions still run in sample(), including on invisible carrier particles.
            return this.size.stream().noneMatch(program -> program.expressions() == null && program.constant() <= 0);
        }

        static Billboard read(final JsonObject value) throws IOException {
            final var mode = BedrockParticleFacing.Mode.read(value.has("facing_camera_mode")
                    ? value.get("facing_camera_mode").getAsString() : "lookat_xyz");
            final Direction direction = Direction.read(value.get("direction"));
            final List<String> diagnostics = new ArrayList<>(direction.diagnostics);
            final JsonObject uv = direction.readUv && value.has("uv") ? value.getAsJsonObject("uv") : new JsonObject();
            final float inverseWidth = inverseDimension(uv.get("texture_width"), diagnostics);
            final float inverseHeight = inverseDimension(uv.get("texture_height"), diagnostics);
            // Presence selects the flipbook branch even when its section has the wrong type.
            // That branch never reads the ordinary UV expressions.
            final boolean declaresFlipbook = uv.has("flipbook");
            final Flipbook flipbook = declaresFlipbook ? Flipbook.read(uv.get("flipbook"), diagnostics) : null;
            return new Billboard(vector(value.get("size"), 2, 1),
                    vector(declaresFlipbook ? null : uv.get("uv"), 2, 0),
                    vector(declaresFlipbook ? null : uv.get("uv_size"), 2, 1),
                    inverseWidth, inverseHeight, flipbook, mode, direction, List.copyOf(diagnostics));
        }

        private static float inverseDimension(final JsonElement value, final List<String> diagnostics) {
            if (value == null || value.isJsonNull()) return 1;
            if (value.isJsonPrimitive() && value.getAsJsonPrimitive().isBoolean()) return 1;
            if (value.isJsonPrimitive() && value.getAsJsonPrimitive().isNumber()
                    && value.getAsString().matches("-?[0-9]+"))
                return 1F / Math.max(1, value.getAsBigInteger().intValue());
            diagnostics.add("Particle texture dimension must be an integer. Used one.");
            return 1;
        }

        View sample(final BedrockMolang environment, final float age, final float lifetime,
                    final Vector3f velocity, final Vector3f previousDirection) {
            return environment.evaluateGroup(() -> {
                final float width = Math.max(0, environment.evaluate(this.size.get(0), 1));
                final float height = Math.max(0, environment.evaluate(this.size.get(1), 1));
                final float u, v, u1, v1;
                if (this.flipbook != null) {
                    final float frame = this.flipbook.frame(environment, age, lifetime);
                    // The native updater evaluates max_frame, base V, then base U.
                    v = environment.evaluate(this.flipbook.base.get(1), 0) + this.flipbook.stepV * frame;
                    u = frame * this.flipbook.stepU + environment.evaluate(this.flipbook.base.get(0), 0);
                    u1 = (this.flipbook.sizeU + u) * this.inverseWidth;
                    v1 = (this.flipbook.sizeV + v) * this.inverseHeight;
                } else {
                    u = environment.evaluate(this.uv.get(0), 0);
                    v = environment.evaluate(this.uv.get(1), 0);
                    u1 = environment.evaluate(this.uvSize.get(0), 1) * this.inverseWidth + u * this.inverseWidth;
                    v1 = environment.evaluate(this.uvSize.get(1), 1) * this.inverseHeight + v * this.inverseHeight;
                }
                this.direction.sample(environment, velocity, previousDirection);
                return new View(width, height, u * this.inverseWidth, v * this.inverseHeight, u1, v1);
            });
        }
    }

    record Flipbook(List<BedrockMolang.Program> base, float sizeU, float sizeV, float stepU, float stepV,
                    BedrockMolang.Program frames, float fps, boolean stretch, boolean loop) {
        static Flipbook read(final JsonElement value, final List<String> diagnostics) throws IOException {
            if (!value.isJsonNull() && !value.isJsonObject()) return null;
            final JsonObject object = value.isJsonNull() ? new JsonObject() : value.getAsJsonObject();
            final List<BedrockMolang.Program> base;
            final JsonElement declaredBase = object.get("base_UV");
            if (declaredBase == null || declaredBase.isJsonNull()) {
                diagnostics.add("Particle flipbook base UV is missing. Used zero.");
                base = vector(null, 2, 0);
            } else if (!declaredBase.isJsonArray() || declaredBase.getAsJsonArray().size() != 2) {
                diagnostics.add("Particle flipbook base UV must have two components. Used zero.");
                base = vector(null, 2, 0);
            } else {
                final List<BedrockMolang.Program> programs = new ArrayList<>(2);
                for (final JsonElement axis : declaredBase.getAsJsonArray())
                    programs.add(expression(axis, 0, false, diagnostics));
                base = List.copyOf(programs);
            }
            final float[] size = constantVector(object.get("size_UV"), 1, diagnostics);
            final float[] step = constantVector(object.get("step_UV"), 0, diagnostics);
            return new Flipbook(base, size[0], size[1], step[0], step[1],
                    expression(object.get("max_frame"), 1, true, diagnostics),
                    constant(object.get("frames_per_second"), 0, diagnostics),
                    flag(object.get("stretch_to_lifetime"), diagnostics), flag(object.get("loop"), diagnostics));
        }

        private static BedrockMolang.Program expression(final JsonElement value, final float fallback,
                                                        final boolean required, final List<String> diagnostics) throws IOException {
            if (value == null || value.isJsonNull()) {
                diagnostics.add(required ? "Particle flipbook frame count is missing. Used one."
                        : "Particle flipbook base component must be a number or Molang expression. Used zero.");
                return new BedrockMolang.Program(fallback, null);
            }
            if (value.isJsonPrimitive()) {
                if (value.getAsJsonPrimitive().isNumber()) return new BedrockMolang.Program(value.getAsFloat(), null);
                if (value.getAsJsonPrimitive().isBoolean()) return new BedrockMolang.Program(value.getAsBoolean() ? 1 : 0, null);
                try {
                    return BedrockMolang.Program.parse(value, fallback);
                } catch (ParseException invalid) {
                    diagnostics.add("Could not parse particle flipbook expression. Retained its default.");
                    return new BedrockMolang.Program(fallback, null);
                }
            }
            diagnostics.add("Particle flipbook field must be a number or Molang expression. Retained its default.");
            return new BedrockMolang.Program(fallback, null);
        }

        private static float[] constantVector(final JsonElement value, final float fallback, final List<String> diagnostics) {
            if (value == null || value.isJsonNull()) return new float[]{fallback, fallback};
            if (!value.isJsonArray() || value.getAsJsonArray().size() != 2) {
                diagnostics.add("Particle flipbook size and step must have two numeric components. Retained their defaults.");
                return new float[]{fallback, fallback};
            }
            return new float[]{constant(value.getAsJsonArray().get(0), fallback, diagnostics),
                    constant(value.getAsJsonArray().get(1), fallback, diagnostics)};
        }

        private static float constant(final JsonElement value, final float fallback, final List<String> diagnostics) {
            if (value == null || value.isJsonNull()) return fallback;
            if (value.isJsonPrimitive()) {
                if (value.getAsJsonPrimitive().isNumber()) return value.getAsFloat();
                if (value.getAsJsonPrimitive().isBoolean()) return value.getAsBoolean() ? 1 : 0;
            }
            diagnostics.add("Particle flipbook numeric field has an invalid type. Retained its default.");
            return fallback;
        }

        private static boolean flag(final JsonElement value, final List<String> diagnostics) {
            if (value == null || value.isJsonNull()) return false;
            if (value.isJsonPrimitive() && value.getAsJsonPrimitive().isBoolean()) return value.getAsBoolean();
            diagnostics.add("Particle flipbook flag must be a Boolean. Used false.");
            return false;
        }

        float frame(final BedrockMolang environment, final float age, final float lifetime) {
            final float frames = environment.evaluate(this.frames, 1);
            final float rate = this.stretch ? 1F / (lifetime / frames) : this.fps;
            final float clock = rate * age;
            final float frame = (float) Math.copySign(Math.floor(Math.abs(clock) + .5D), clock);
            return this.loop ? frame % frames : frame >= frames ? frames - 1 : frame;
        }
    }

    record Direction(boolean custom, List<BedrockMolang.Program> vector, float thresholdSquared,
                     boolean readUv, List<String> diagnostics) {
        private static final float DEFAULT_THRESHOLD_SQUARED = .01F;

        static Direction read(final JsonElement value) throws IOException {
            final List<BedrockMolang.Program> zero = BedrockParticleEffect.vector(null, 3, 0);
            if (value == null) return new Direction(false, zero, DEFAULT_THRESHOLD_SQUARED, true, List.of());
            // Native JSON treats null as an empty object here, rather than an absent section.
            if (!value.isJsonNull() && !value.isJsonObject())
                return new Direction(false, zero, DEFAULT_THRESHOLD_SQUARED, false,
                        List.of("Invalid particle direction section. Retained defaults and skipped UV settings."));
            final JsonObject object = value.isJsonNull() ? new JsonObject() : value.getAsJsonObject();
            final JsonElement declaredMode = object.get("mode");
            final String mode = declaredMode != null && declaredMode.isJsonPrimitive() && declaredMode.getAsJsonPrimitive().isString()
                    ? declaredMode.getAsString() : "derive_from_velocity";
            if (mode.equals("derive_from_velocity")) {
                final JsonElement speed = object.get("min_speed_threshold");
                if (speed == null || speed.isJsonNull()) return new Direction(false, zero, 0, true, List.of());
                if (!speed.isJsonPrimitive() || speed.getAsJsonPrimitive().isString())
                    return new Direction(false, zero, 0, true, List.of("Particle speed threshold must be a number. Used zero."));
                final float threshold = speed.getAsJsonPrimitive().isBoolean() ? (speed.getAsBoolean() ? 1 : 0) : speed.getAsFloat();
                return new Direction(false, zero, threshold * threshold, true, List.of());
            }
            if (!mode.equals("custom"))
                return new Direction(false, zero, DEFAULT_THRESHOLD_SQUARED, true,
                        List.of("Unknown particle direction mode. Retained the default direction."));
            if (!object.has("custom_direction"))
                return new Direction(false, zero, DEFAULT_THRESHOLD_SQUARED, false,
                        List.of("Custom particle direction is missing. Retained defaults and skipped UV settings."));
            final JsonElement vector = object.get("custom_direction");
            if (!vector.isJsonArray() || vector.getAsJsonArray().size() != 3)
                return new Direction(true, zero, DEFAULT_THRESHOLD_SQUARED, true,
                        List.of("Custom particle direction must have three components. Used the zero vector."));
            final List<BedrockMolang.Program> programs = new ArrayList<>(3);
            final List<String> diagnostics = new ArrayList<>();
            for (final JsonElement axis : vector.getAsJsonArray()) {
                if (!axis.isJsonPrimitive()) {
                    diagnostics.add("Custom particle direction component " + programs.size() + " must be a number or Molang expression. Used zero.");
                    programs.add(new BedrockMolang.Program(0, null));
                } else if (axis.getAsJsonPrimitive().isBoolean()) {
                    programs.add(new BedrockMolang.Program(axis.getAsBoolean() ? 1 : 0, null));
                } else if (axis.getAsJsonPrimitive().isNumber()) {
                    // Native numeric array fields retain their float value, including overflow.
                    programs.add(new BedrockMolang.Program(axis.getAsFloat(), null));
                } else {
                    try {
                        programs.add(BedrockMolang.Program.parse(axis, 0));
                    } catch (ParseException invalid) {
                        diagnostics.add("Could not parse custom particle direction component " + programs.size() + ". Used zero.");
                        programs.add(new BedrockMolang.Program(0, null));
                    }
                }
            }
            return new Direction(true, List.copyOf(programs), DEFAULT_THRESHOLD_SQUARED, true, List.copyOf(diagnostics));
        }

        void sample(final BedrockMolang environment, final Vector3f velocity, final Vector3f previous) {
            if (this.custom) previous.set(evaluated(this.vector, environment));
            else if (velocity.lengthSquared() > this.thresholdSquared)
                previous.set(velocity).mul(1F / (float) Math.sqrt(velocity.lengthSquared()));
        }
    }

    record View(float width, float height, float u0, float v0, float u1, float v1) {}
    private record Stop(float time, List<BedrockMolang.Program> color) {}
    private record Tint(List<Stop> stops, BedrockMolang.Program interpolant) {
        static Tint read(final JsonElement color) throws IOException {
            final List<Stop> stops = new ArrayList<>();
            if (color != null && color.isJsonObject()) {
                final var object = color.getAsJsonObject();
                final var gradient = object.get("gradient");
                if (gradient == null) throw new IOException("Missing particle tint gradient");
                if (gradient.isJsonArray()) {
                    final var array = gradient.getAsJsonArray();
                    if (array.isEmpty() || array.size() > 256) throw new IOException("Invalid particle tint gradient");
                    for (int index = 0; index < array.size(); index++)
                        stops.add(new Stop(array.size() == 1 ? 0 : (float) index / (array.size() - 1), color(array.get(index))));
                } else {
                    for (final var entry : gradient.getAsJsonObject().entrySet()) {
                        final float time = Float.parseFloat(entry.getKey());
                        if (!Float.isFinite(time) || stops.size() >= 256) throw new IOException("Invalid particle tint stop");
                        stops.add(new Stop(time, color(entry.getValue())));
                    }
                }
                if (stops.isEmpty()) throw new IOException("Empty particle tint gradient");
                stops.sort(Comparator.comparingDouble(Stop::time));
                return new Tint(List.copyOf(stops), program(object, "interpolant", 0));
            }
            return new Tint(List.of(new Stop(0, color(color))), null);
        }

        BedrockMolangColor sample(final BedrockMolang environment) {
            final float time = environment.evaluate(this.interpolant, 0);
            Stop before = this.stops.getFirst(), after = before;
            for (final Stop stop : this.stops) {
                after = stop;
                if (stop.time >= time) break;
                before = stop;
            }
            final float blend = after.time == before.time ? 0 : Math.clamp((time - before.time) / (after.time - before.time), 0, 1);
            final float[] channels = new float[4];
            for (int channel = 0; channel < 4; channel++) {
                final float from = environment.evaluate(before.color.get(channel), 1);
                final float to = before == after ? from : environment.evaluate(after.color.get(channel), 1);
                channels[channel] = from + (to - from) * blend;
            }
            return new BedrockMolangColor(channels[0], channels[1], channels[2], channels[3]);
        }

        private static List<BedrockMolang.Program> color(final JsonElement value) throws IOException {
            if (value == null) return vector(null, 4, 1);
            if (value.isJsonPrimitive() && value.getAsJsonPrimitive().isString()) {
                final String hex = value.getAsString();
                if (!hex.matches("#[a-fA-F0-9]{6}(?:[a-fA-F0-9]{2})?")) throw new IOException("Invalid particle tint color");
                final long packed = Long.parseLong(hex.substring(1), 16);
                return List.of(constant((packed >>> 16 & 255) / 255F), constant((packed >>> 8 & 255) / 255F),
                        constant((packed & 255) / 255F), constant(hex.length() == 7 ? 1 : (packed >>> 24 & 255) / 255F));
            }
            final var array = value.getAsJsonArray();
            if (array.size() != 3 && array.size() != 4) throw new IOException("Invalid particle tint channels");
            final List<BedrockMolang.Program> result = new ArrayList<>();
            for (final JsonElement channel : array) result.add(BedrockMolang.Program.parse(channel, 1));
            if (result.size() == 3) result.add(constant(1));
            return List.copyOf(result);
        }
    }

    private enum RateKind { INSTANT, STEADY, MANUAL }

    private record Rate(RateKind kind, BedrockMolang.Program expression, BedrockMolang.Program capacity) {}

    static int manualCapacity(final float value) {
        // Native converts through unsigned 64-bit before applying the 2,000-particle cap.
        return !Float.isFinite(value) || value <= -1 || value >= 2000 ? 2000 : (int) value;
    }
    static int boundedCount(final float value, final int maximum) {
        return Float.isFinite(value) ? (int) Math.clamp(value, 0, maximum) : 0;
    }
    private static void randomVariables(final BedrockMolang environment, final RandomGenerator random) {
        for (int index = 1; index <= 4; index++) environment.variable("emitter_random_" + index, random.nextFloat());
    }
    static Vector3f evaluated(final List<BedrockMolang.Program> values, final BedrockMolang environment) {
        return new Vector3f(environment.evaluate(values.get(0), 0), environment.evaluate(values.get(1), 0), environment.evaluate(values.get(2), 0));
    }
    static List<BedrockMolang.Program> vector(final JsonElement value, final int length, final float fallback) throws IOException {
        final List<BedrockMolang.Program> result = new ArrayList<>();
        if (value != null && (!value.isJsonArray() || value.getAsJsonArray().size() != length)) throw new IOException("Invalid particle vector");
        for (int index = 0; index < length; index++) result.add(BedrockMolang.Program.parse(value == null ? null : value.getAsJsonArray().get(index), fallback));
        return List.copyOf(result);
    }
    private static BedrockMolang.Program constant(final float value) { return new BedrockMolang.Program(value, null); }
    static BedrockMolang.Program program(final JsonObject value, final String name, final float fallback) throws IOException {
        return BedrockMolang.Program.parse(value.get(name), fallback);
    }
    static JsonObject object(final JsonObject value, final String name) {
        return value.has("minecraft:" + name) ? value.getAsJsonObject("minecraft:" + name) : new JsonObject();
    }
    static boolean bool(final JsonObject value, final String name) { return value.has(name) && value.get(name).getAsBoolean(); }
    private static float number(final JsonObject value, final String name, final float fallback) throws IOException {
        final float result = value.has(name) ? value.get(name).getAsFloat() : fallback;
        if (!Float.isFinite(result) || Math.abs(result) > 32768) throw new IOException("Invalid particle number");
        return result;
    }
}
