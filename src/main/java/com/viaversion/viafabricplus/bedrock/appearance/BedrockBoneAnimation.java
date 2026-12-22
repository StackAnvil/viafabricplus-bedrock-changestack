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

import com.google.gson.JsonPrimitive;
import net.pistonmaster.cubeconverter.animation.AnimationClip;
import net.pistonmaster.cubeconverter.animation.AnimationTiming;
import net.pistonmaster.cubeconverter.animation.BoneTrack;
import net.pistonmaster.cubeconverter.animation.ChannelSampler;
import net.pistonmaster.cubeconverter.animation.Expression;
import com.google.gson.JsonObject;

import java.io.IOException;
import org.joml.Vector3f;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import net.pistonmaster.cubeconverter.molang.parser.ParseException;

/** Immutable animation tracks with a separate Molang environment for each playback. */
public final class BedrockBoneAnimation {
    private final float length;
    private final boolean loop;
    private final boolean holdLastFrame;
    private final boolean overridePose;
    private final Map<String, Bone> bones;
    private final BedrockMolang.Program blendWeight;
    private final BedrockMolang.Program timeUpdate;
    private final BedrockMolang.Program startDelay;
    private final BedrockMolang.Program loopDelay;
    private final List<TimelineEntry> timeline;
    private final List<BedrockAnimationSound> sounds;
    private final List<BedrockAnimationParticle> particles;

    private BedrockBoneAnimation(
            final float length,
            final boolean loop,
            final boolean holdLastFrame,
            final boolean overridePose,
            final Map<String, Bone> bones,
            final BedrockMolang.Program blendWeight,
            final BedrockMolang.Program timeUpdate,
            final BedrockMolang.Program startDelay,
            final BedrockMolang.Program loopDelay,
            final List<TimelineEntry> timeline,
            final List<BedrockAnimationSound> sounds,
            final List<BedrockAnimationParticle> particles) {
        this.length = length;
        this.loop = loop;
        this.holdLastFrame = holdLastFrame;
        this.overridePose = overridePose;
        this.bones = bones;
        this.blendWeight = blendWeight;
        this.timeUpdate = timeUpdate;
        this.startDelay = startDelay;
        this.loopDelay = loopDelay;
        this.timeline = timeline;
        this.sounds = sounds;
        this.particles = particles;
    }

    public float length() {
        return this.length;
    }

    public boolean loop() {
        return this.loop;
    }

    public boolean holdLastFrame() {
        return this.holdLastFrame;
    }

    public boolean overridePose() {
        return this.overridePose;
    }

    private static final Vector ZERO = new Vector(0, 0, 0);
    private static final Vector ONE = new Vector(1, 1, 1);

    public static BedrockBoneAnimation parse(final JsonObject animation) throws IOException {
        try {
            final var clip = AnimationClip.read(AnimationInput.document(animation), 256, 4096, 4096, 600);
            final var timing = clip.timing();
            final float length = timing.duration() == null && clip.length() == 0 ? 1 : clip.length();
            if (length <= 0) throw new IOException("Invalid animation length");
            final Map<String, Bone> bones = new LinkedHashMap<>();
            for (final var entry : clip.bones().entrySet()) {
                final var bone = entry.getValue();
                bones.put(entry.getKey(), new Bone(new Channel(bone.position()), new Channel(bone.rotation()),
                        new Channel(bone.scale()), bone.entityRelative()));
            }
            final List<TimelineEntry> timeline = new ArrayList<>();
            for (final var script : clip.events().scripts())
                TimelineEntry.add(timeline, script.time(), new JsonPrimitive(script.source()));
            return new BedrockBoneAnimation(length, timing.loop() == AnimationTiming.Loop.REPEAT,
                    timing.loop() == AnimationTiming.Loop.HOLD, timing.overridePrevious(), Map.copyOf(bones),
                    AnimationInput.compile(timing.weight()),
                    timing.timeUpdate() == null ? null : AnimationInput.compile(timing.timeUpdate()),
                    AnimationInput.compile(timing.startDelay()), AnimationInput.compile(timing.loopDelay()),
                    List.copyOf(timeline), BedrockAnimationSound.from(clip.events()), BedrockAnimationParticle.from(clip.events()));
        } catch (RuntimeException e) {
            throw new IOException("Invalid Bedrock bone animation", e);
        }
    }

    private record TimelineEntry(float time, BedrockMolang.Program script) {
        private static void add(final List<TimelineEntry> entries, final float time, final JsonPrimitive script)
                throws IOException {
            final BedrockMolang.Program program;
            try {
                program = BedrockMolang.Program.parse(script, 0);
            } catch (final ParseException malformed) {
                // Native keeps the animation and other timeline scripts after a syntax error.
                entries.add(new TimelineEntry(time, new BedrockMolang.Program(0, null)));
                return;
            }
            entries.add(new TimelineEntry(time, program));
        }
    }

    public Playback playback() {
        return new Playback(new BedrockMolang());
    }

    Playback playback(final BedrockMolang molang) {
        return new Playback(molang);
    }

    void compose(
            final Map<String, Transform> pose,
            final Map<String, Transform> sampled,
            final float weight) {
        sampled.forEach(
                (name, transform) -> {
                    final Transform previous =
                            pose.getOrDefault(name, new Transform(ZERO, ZERO, ONE, false));
                    final Transform base =
                            this.overridePose ? new Transform(ZERO, ZERO, ONE, false) : previous;
                    pose.put(
                            name,
                            new Transform(
                                    base.position.add(transform.position.multiply(weight)),
                                    base.rotation.add(transform.rotation.multiply(weight)),
                                    base.scale.multiply(transform.scale.blend(ONE, weight)), base.entityRelativeRotation || transform.entityRelativeRotation));
                });
    }

    static void blendStates(
            final Map<String, Transform> pose,
            final Map<String, Transform> before,
            final Map<String, Transform> after,
            final float fraction) {
        final var names = new HashSet<>(before.keySet());
        names.addAll(after.keySet());
        final Transform identity = new Transform(ZERO, ZERO, ONE, false);
        for (final String name : names) {
            final Transform base = pose.getOrDefault(name, identity),
                    old = before.getOrDefault(name, identity),
                    next = after.getOrDefault(name, identity);
            pose.put(
                    name,
                    new Transform(
                            base.position.add(old.position.interpolate(next.position, fraction)),
                            base.rotation.add(
                                    new Vector(
                                            angle(old.rotation.x, next.rotation.x, fraction),
                                            angle(old.rotation.y, next.rotation.y, fraction),
                                            angle(old.rotation.z, next.rotation.z, fraction))),
                            base.scale.multiply(old.scale.interpolate(next.scale, fraction)),
                            base.entityRelativeRotation
                                    || old.entityRelativeRotation
                                    || next.entityRelativeRotation));
        }
    }

    static void weightController(
            final Map<String, Transform> pose,
            final Map<String, Transform> previous,
            final float weight) {
        final Transform identity = new Transform(ZERO, ZERO, ONE, false);
        // A native controller weights its completed contribution in addition to its state children.
        pose.replaceAll((name, next) -> {
            final Transform before = previous.getOrDefault(name, identity);
            if (before == next) return next;
            return new Transform(
                    before.position.interpolate(next.position, weight),
                    before.rotation.interpolate(next.rotation, weight),
                    before.scale.interpolate(next.scale, weight), next.entityRelativeRotation);
        });
    }

    private static float angle(final float before, final float after, final float fraction) {
        final float shifted = after - before + 180;
        final float remainder = shifted % 360;
        return before + ((remainder < 0 ? remainder + 360 : remainder) - 180) * fraction;
    }

    public final class Playback {
        private final BedrockMolang molang;
        private float previousElapsed = Float.NaN;
        private float clock;
        private float previousEventTime = -1;
        private float delay = Float.NaN;
        private boolean completed;
        private Map<String, Transform> pose = Map.of();

        private Playback(final BedrockMolang molang) {
            this.molang = molang;
        }

        /** Creates independent clocks and variables for another render perspective. */
        public Playback fork() { return BedrockBoneAnimation.this.playback(); }

        /** Whether this playback has reached its end at least once, including a loop. */
        public boolean completed() {
            return this.completed;
        }

        /** A stopped track contributes no pose; held tracks retain their final frame. */
        public boolean stopped() {
            return !loop && !holdLastFrame && this.clock > length;
        }

        public Map<String, Transform> sample(final float elapsed, final Map<String, ?> queries) {
            return this.sample(elapsed, queries, Map.of());
        }

        public Map<String, Transform> sample(
                final float elapsed, final Map<String, ?> queries,
                final boolean eventsEnabled, final Consumer<BedrockAnimationSound> sounds) {
            return this.sample(elapsed, queries, Map.of(), eventsEnabled, sounds);
        }

        Map<String, Transform> sample(
                final float elapsed,
                final Map<String, ?> queries,
                final Map<String, Transform> currentPose) {
            return this.sample(elapsed, queries, currentPose, true, null);
        }

        public Map<String, Transform> sample(
                final float elapsed, final Map<String, ?> queries, final boolean eventsEnabled,
                final Consumer<BedrockAnimationSound> soundOutput,
                final Consumer<BedrockAnimationParticle.Cue> particleOutput) {
            return this.sample(elapsed, queries, Map.of(), eventsEnabled, soundOutput, particleOutput);
        }

        Map<String, Transform> sample(
                final float elapsed, final Map<String, ?> queries,
                final Map<String, Transform> currentPose, final boolean eventsEnabled,
                final Consumer<BedrockAnimationSound> soundOutput) {
            return this.sample(elapsed, queries, currentPose, eventsEnabled, soundOutput, null);
        }

        Map<String, Transform> sample(
                final float elapsed, final Map<String, ?> queries,
                final Map<String, Transform> currentPose, final boolean eventsEnabled,
                final Consumer<BedrockAnimationSound> soundOutput,
                final Consumer<BedrockAnimationParticle.Cue> particleOutput) {
            if (!Float.isFinite(elapsed)) return Map.of();
            final float time = Math.max(0, elapsed);
            if (time < this.previousElapsed) {
                this.previousElapsed = Float.NaN;
                this.clock = 0;
                this.previousEventTime = -1;
                this.delay = Float.NaN;
                this.completed = false;
            }
            if (time == this.previousElapsed) return this.pose;
            float delta = Float.isNaN(this.previousElapsed) ? time : time - this.previousElapsed;
            this.previousElapsed = time;
            this.pose = Map.of();
            this.molang.queries(queries, this.clock, time, delta);
            final float weight = Math.clamp(this.molang.evaluate(blendWeight, 1), 0, 1);
            if (weight < Math.ulp(1F)) return this.pose;
            if (Float.isNaN(this.delay))
                this.delay = Math.max(0, this.molang.evaluate(startDelay, 0));
            if (this.delay > 0) {
                this.delay -= delta;
                // The target player retains the full delta when delay reaches exactly zero.
                if (this.delay < 0) delta = -this.delay;
            }
            if (this.delay > 0) return this.pose;
            this.molang.queries(queries, this.clock, time, delta);
            this.clock = this.molang.evaluate(timeUpdate, this.clock + delta);
            if (this.clock >= length) {
                this.completed = true;
                this.delay = 0;
            }
            if (holdLastFrame) this.clock = Math.min(this.clock, length);
            else if (loop && this.completed) {
                // The native completion flag persists, so this runs on every later active update.
                this.delay = Math.max(0, this.molang.evaluate(loopDelay, 0));
                if (this.clock > length) {
                    this.previousEventTime = -1;
                    this.clock %= length;
                }
            }
            if (this.stopped()) return this.pose;
            this.molang.queries(queries, this.clock, time, delta);
            final Map<String, Transform> result = new LinkedHashMap<>();
            bones.forEach(
                    (name, bone) -> {
                        final Transform current =
                                overridePose
                                        ? new Transform(ZERO, ZERO, ONE, false)
                                        : currentPose.getOrDefault(
                                                name, new Transform(ZERO, ZERO, ONE, false));
                        result.put(
                                name,
                                new Transform(
                                        bone.position()
                                                .sample(this.clock, this.molang, current.position())
                                                .blend(ZERO, weight),
                                        bone.rotation()
                                                .sample(this.clock, this.molang, current.rotation())
                                                .blend(ZERO, weight),
                                        bone.scale()
                                                .sample(this.clock, this.molang, current.scale())
                                                .blend(ONE, weight),
                                        bone.entityRelativeRotation));
                    });
            this.pose = Collections.unmodifiableMap(result);
            if (eventsEnabled) {
                if (particleOutput != null)
                    for (final BedrockAnimationParticle particle : particles)
                        if (this.previousEventTime < particle.time() && particle.time() <= this.clock)
                            particleOutput.accept(new BedrockAnimationParticle.Cue(particle, this.molang.copy()));
                if (soundOutput != null)
                    for (final BedrockAnimationSound sound : sounds)
                        if (this.previousEventTime < sound.time() && sound.time() <= this.clock)
                            soundOutput.accept(sound);
                for (final TimelineEntry entry : timeline)
                    if (this.previousEventTime < entry.time && entry.time <= this.clock)
                        this.molang.evaluate(entry.script, 0);
            }
            this.previousEventTime = this.clock;
            return this.pose;
        }
    }

    public record Transform(Vector position, Vector rotation, Vector scale, boolean entityRelativeRotation) {}

    public record Vector(float x, float y, float z) {
        private Vector add(final Vector value) {
            return new Vector(this.x + value.x, this.y + value.y, this.z + value.z);
        }

        private Vector multiply(final float value) {
            return new Vector(this.x * value, this.y * value, this.z * value);
        }

        private Vector multiply(final Vector value) {
            return new Vector(this.x * value.x, this.y * value.y, this.z * value.z);
        }

        private Vector blend(final Vector base, final float weight) {
            return new Vector(
                    base.x + (this.x - base.x) * weight,
                    base.y + (this.y - base.y) * weight,
                    base.z + (this.z - base.z) * weight);
        }

        private Vector interpolate(final Vector next, final float fraction) {
            return next.blend(this, fraction);
        }

    }

    private record Bone(Channel position, Channel rotation, Channel scale, boolean entityRelativeRotation) {}

    private static final class Channel {
        private final BoneTrack.Channel track;
        private final Map<Expression, BedrockMolang.Program> programs = new HashMap<>();

        private Channel(final BoneTrack.Channel track) throws IOException {
            this.track = track;
            for (final var frame : track.frames()) {
                compile(frame.pre());
                if (frame.pre() != frame.post()) compile(frame.post());
            }
        }

        private void compile(final BoneTrack.Value value) throws IOException {
            if (value instanceof BoneTrack.Components vector) {
                compile(vector.x());
                compile(vector.y());
                compile(vector.z());
            } else if (value instanceof BoneTrack.Rotations rotations) {
                for (final var step : rotations.steps()) compile(step.angle());
            }
        }

        private void compile(final Expression value) throws IOException {
            if (value instanceof Expression.Script && !programs.containsKey(value))
                programs.put(value, AnimationInput.compile(value));
        }

        private Vector sample(final float time, final BedrockMolang molang, final Vector current) {
            final var result = ChannelSampler.sample(track, time, new Vector3f(current.x, current.y, current.z),
                    (expression, component, fraction) -> {
                        molang.keyFrameLerpTime(fraction);
                        return expression instanceof Expression.Constant constant ? constant.value()
                                : molang.evaluate(programs.get(expression), component);
                    });
            return new Vector(result.x, result.y, result.z);
        }
    }
}
