/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.appearance;

import com.mojang.blaze3d.audio.Channel;
import com.mojang.blaze3d.audio.Library;
import com.mojang.blaze3d.audio.SoundBuffer;
import com.viaversion.viafabricplus.bedrock.ViaFabricPlusBedrock;
import com.viaversion.viafabricplus.bedrock.injection.access.IBedrockChannelAccess;
import com.viaversion.viafabricplus.bedrock.injection.access.IBedrockSoundEngine;
import com.viaversion.viafabricplus.bedrock.injection.mixin.features.sound.MixinBedrockChannel;
import com.viaversion.viafabricplus.bedrock.injection.mixin.features.sound.MixinBedrockSoundManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.sounds.AudioStream;
import net.minecraft.client.sounds.ChannelAccess;
import net.minecraft.client.sounds.SoundEngine;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;
import org.lwjgl.openal.AL;
import org.lwjgl.openal.AL10;
import org.lwjgl.openal.AL11;

import javax.sound.sampled.AudioFormat;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.util.Arrays;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

/** Bedrock PCM channels in the client's existing audio device and listener. */
public final class BedrockSoundPlayback {
    private static final long MAX_ACTIVE_PCM_BYTES = 128L * 1024 * 1024;
    private static final Map<String, SoundSource> CATEGORIES = Map.of(
            "ambient", SoundSource.AMBIENT, "block", SoundSource.BLOCKS,
            "hostile", SoundSource.HOSTILE, "neutral", SoundSource.NEUTRAL,
            "player", SoundSource.PLAYERS, "record", SoundSource.RECORDS,
            "weather", SoundSource.WEATHER);
    private static final Map<SoundEngine, State> STATES = new ConcurrentHashMap<>();
    private static final ExecutorService DECODER = Executors.newSingleThreadExecutor(
            Thread.ofPlatform().daemon().name("Bedrock sound decoder").factory());

    private BedrockSoundPlayback() {}

    static void play(final BedrockResourceLibrary resources, final String event, final Vec3 position) {
        // The native attached-sound backend snapshots position once and uses 2/1.
        play(event, position, () -> resources.soundEvent(event, bound -> ThreadLocalRandom.current().nextInt(bound), 2, 1, false));
    }

    static void playLevel(final BedrockResourceLibrary resources, final String event, final Vec3 position) {
        play(event, position, () -> resources.levelSoundEvent(event, ThreadLocalRandom.current()));
    }

    private static void play(final String event, final Vec3 position, final Resolver resolver) {
        final Minecraft minecraft = Minecraft.getInstance();
        final SoundEngine engine = ((MixinBedrockSoundManager) minecraft.getSoundManager()).viaFabricPlusBedrock$engine();
        final var access = (IBedrockSoundEngine) engine;
        if (!access.viaFabricPlusBedrock$isLoaded()) return;
        final State state = STATES.computeIfAbsent(engine, _ -> new State());
        if (state.abandoned) return;
        if (state.pending.incrementAndGet() > 32) { state.pending.decrementAndGet(); return; }
        final long generation = state.generation.get();
        DECODER.execute(() -> {
            try {
                if (state.generation.get() != generation) return;
                final var sound = resolver.resolve();
                if (sound == null) return;
                final int size = sound.audio().pcm().length;
                // Reserve before queuing onto the client: decoded requests count toward the cap too.
                if (state.bytes.addAndGet(size) > MAX_ACTIVE_PCM_BYTES) { state.bytes.addAndGet(-size); return; }
                minecraft.execute(() -> {
                    if (state.generation.get() != generation || !access.viaFabricPlusBedrock$isLoaded()) {
                        state.bytes.addAndGet(-size);
                        return;
                    }
                    final ChannelAccess channels = access.viaFabricPlusBedrock$channels();
                    channels.createHandle(sound.selection().sample().stream() ? Library.Pool.STREAMING : Library.Pool.STATIC)
                            .whenComplete((handle, error) -> {
                                if (error != null || handle == null) {
                                    state.bytes.addAndGet(-size);
                                    if (error != null) ViaFabricPlusBedrock.impl().logger()
                                            .warn("Could not allocate Bedrock animation sound channel", error);
                                    return;
                                }
                                if (state.generation.get() != generation) {
                                    ((IBedrockChannelAccess) channels).viaFabricPlusBedrock$release(
                                            handle, () -> state.bytes.addAndGet(-size));
                                    return;
                                }
                                handle.execute(channel -> {
                                    if (state.generation.get() != generation) {
                                        ((IBedrockChannelAccess) channels).viaFabricPlusBedrock$release(
                                                handle, () -> state.bytes.addAndGet(-size));
                                        return;
                                    }
                                    start(state, handle, channel, sound, position, access);
                                });
                            });
                });
            } catch (Exception error) {
                ViaFabricPlusBedrock.impl().logger().warn("Could not load Bedrock animation sound {}", event, error);
            } finally {
                state.pending.decrementAndGet();
            }
        });
    }

    @FunctionalInterface
    private interface Resolver {
        BedrockBuiltinAssets.Contents.ResolvedSound resolve() throws IOException;
    }

    private static void start(
            final State state, final ChannelAccess.ChannelHandle handle, final Channel channel,
            final BedrockBuiltinAssets.Contents.ResolvedSound sound, final Vec3 position,
            final IBedrockSoundEngine engine) {
        final var audio = sound.audio();
        final var selection = sound.selection();
        final SoundSource category = sound.event().group(CATEGORIES, SoundSource.MASTER);
        final AudioFormat format = new AudioFormat(audio.sampleRate(), 16, audio.channels(), true, false);
        SoundBuffer buffer = null;
        try {
            if (selection.sample().stream()) {
                channel.attachBufferStream(new PcmStream(audio.pcm(), format));
            } else {
                final ByteBuffer pcm = ByteBuffer.allocateDirect(audio.pcm().length);
                pcm.put(audio.pcm()).flip();
                buffer = new SoundBuffer(pcm, format);
                channel.attachStaticBuffer(buffer);
            }
            channel.setPitch(selection.pitch());
            channel.setLooping(false);
            channel.setRelative(!selection.positional());
            channel.setSelfPosition(selection.positional() ? position : Vec3.ZERO);
            final int source = ((MixinBedrockChannel) channel).viaFabricPlusBedrock$source();
            if (selection.positional()) {
                final var attenuation = sound.event().attenuation(BedrockSoundEvent.Rolloff.INVERSE);
                AL10.alSourcei(source, AL10.AL_DISTANCE_MODEL,
                        attenuation.rolloff() == BedrockSoundEvent.Rolloff.INVERSE
                                ? AL10.AL_INVERSE_DISTANCE_CLAMPED : AL11.AL_LINEAR_DISTANCE_CLAMPED);
                AL10.alSourcef(source, AL10.AL_REFERENCE_DISTANCE, attenuation.minimum());
                AL10.alSourcef(source, AL10.AL_MAX_DISTANCE, attenuation.maximum());
                AL10.alSourcef(source, AL10.AL_ROLLOFF_FACTOR, 1);
            } else channel.disableAttenuation();
            final Voice voice = new Voice(buffer, audio.pcm().length, category, selection.volume(), source);
            state.voices.put(handle, voice);
            volume(channel, voice, engine);
            channel.play();
            if (state.paused && !state.pauseExceptions.contains(category)) channel.pause();
        } catch (RuntimeException error) {
            state.voices.remove(handle);
            final SoundBuffer failedBuffer = buffer;
            ((IBedrockChannelAccess) engine.viaFabricPlusBedrock$channels()).viaFabricPlusBedrock$release(handle, () -> {
                if (failedBuffer != null) failedBuffer.discardAlBuffer();
                state.bytes.addAndGet(-audio.pcm().length);
            });
            ViaFabricPlusBedrock.impl().logger().warn("Could not start Bedrock animation sound", error);
        }
    }

    private static void volume(final Channel channel, final Voice voice, final IBedrockSoundEngine engine) {
        final float gain = voice.volume * engine.viaFabricPlusBedrock$categoryGain(1, voice.category);
        AL10.alSourcef(voice.source, AL10.AL_MAX_GAIN,
                AL.getCapabilities().AL_SOFT_gain_clamp_ex ? Math.max(1, gain) : 1);
        channel.setVolume(gain);
    }

    public static void tick(final SoundEngine engine) {
        final State state = STATES.get(engine);
        if (state == null) return;
        final var access = (IBedrockSoundEngine) engine;
        state.voices.forEach((handle, voice) -> {
            if (handle.isStopped()) {
                if (state.voices.remove(handle, voice)) {
                    if (voice.buffer != null) voice.buffer.discardAlBuffer();
                    state.bytes.addAndGet(-voice.bytes);
                }
            } else handle.execute(channel -> volume(channel, voice, access));
        });
    }

    /** Called after vanilla releases every channel, while its OpenAL context still exists. */
    public static void cleared(final SoundEngine engine) {
        final State state = STATES.remove(engine);
        if (state == null) return;
        state.generation.incrementAndGet();
        state.voices.values().forEach(voice -> { if (voice.buffer != null) voice.buffer.discardAlBuffer(); });
        state.voices.clear();
    }

    /** The emergency path has already destroyed the audio context; do not call OpenAL. */
    public static void abandoned(final SoundEngine engine) {
        final State state = STATES.computeIfAbsent(engine, _ -> new State());
        state.abandoned = true;
        state.generation.incrementAndGet();
        state.voices.clear();
    }

    public static void stop() {
        STATES.values().forEach(state -> {
            state.generation.incrementAndGet();
            state.voices.keySet().forEach(handle -> handle.execute(Channel::stop));
        });
    }

    public static void pause(final SoundEngine engine, final SoundSource[] exceptions) {
        final State state = STATES.computeIfAbsent(engine, _ -> new State());
        state.paused = true;
        state.pauseExceptions = Set.copyOf(Arrays.asList(exceptions));
        state.voices.forEach((handle, voice) -> {
            if (!state.pauseExceptions.contains(voice.category)) handle.execute(Channel::pause);
        });
    }

    public static void resume(final SoundEngine engine) {
        final State state = STATES.get(engine);
        if (state != null) { state.paused = false; state.pauseExceptions = Set.of(); }
        // Vanilla resumes every channel in ChannelAccess, including these voices.
    }

    private static final class State {
        private final AtomicLong generation = new AtomicLong(), bytes = new AtomicLong();
        private final AtomicInteger pending = new AtomicInteger();
        private final Map<ChannelAccess.ChannelHandle, Voice> voices = new ConcurrentHashMap<>();
        private volatile boolean paused, abandoned;
        private volatile Set<SoundSource> pauseExceptions = Set.of();
    }

    private record Voice(SoundBuffer buffer, int bytes, SoundSource category, float volume, int source) {}

    private static final class PcmStream implements AudioStream {
        private final AudioFormat format;
        private byte[] pcm;
        private int cursor;

        private PcmStream(final byte[] pcm, final AudioFormat format) { this.pcm = pcm; this.format = format; }
        @Override public AudioFormat getFormat() { return this.format; }
        @Override public ByteBuffer read(final int requested) {
            if (requested < 0) throw new IllegalArgumentException("Negative PCM buffer size");
            final int frames = requested / this.format.getFrameSize();
            final int count = this.pcm == null ? 0
                    : Math.min(frames * this.format.getFrameSize(), this.pcm.length - this.cursor);
            final ByteBuffer bytes = ByteBuffer.allocateDirect(count);
            if (count > 0) { bytes.put(this.pcm, this.cursor, count); this.cursor += count; }
            return bytes.flip();
        }
        @Override public void close() { this.pcm = null; }
    }
}
