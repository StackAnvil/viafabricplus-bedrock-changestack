/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.appearance;

import com.viaversion.viafabricplus.bedrock.ViaFabricPlusBedrock;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.raphimc.viabedrock.api.model.SoundPlaybackMessage;
import net.raphimc.viabedrock.api.resourcepack.NativeSoundLibrary;

import java.io.IOException;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

/** Resolves transported server samples, already licensed assets, or the mapped Java fallback. */
final class BedrockServerSounds {
    private static final java.util.concurrent.atomic.AtomicLong GENERATION = new java.util.concurrent.atomic.AtomicLong();
    private static volatile Snapshot snapshot;

    private BedrockServerSounds() {}

    static void clear() { GENERATION.incrementAndGet(); snapshot = null; }

    private static synchronized BedrockResourceLibrary library() throws IOException {
        final long generation = GENERATION.get();
        final var cached = snapshot;
        final var builtin = BedrockBuiltinAssets.loaded(ViaFabricPlusBedrock.impl().account().get());
        if (cached != null && cached.generation == generation && cached.builtin == builtin) return cached.library;
        final List<java.util.Map<String, byte[]>> packs;
        if (cached != null && cached.generation == generation) packs = cached.packs;
        else {
            final var resource = Minecraft.getInstance().getResourceManager()
                    .getResource(Identifier.fromNamespaceAndPath("viabedrock", "sound_library.zip"));
            if (resource.isPresent()) {
                try (var input = resource.get().open()) {
                    final var sounds = NativeSoundLibrary.decode(input);
                    final var translations = Minecraft.getInstance().getResourceManager()
                            .getResource(Identifier.fromNamespaceAndPath("viabedrock", "sound_translations.zip"));
                    if (translations.isPresent()) {
                        final List<java.util.Map<String, byte[]>> text;
                        try (var stream = translations.get().open()) { text = NativeSoundLibrary.decodeTranslations(stream); }
                        if (text.size() != sounds.size()) throw new IOException("Mismatched native sound translation packs");
                        final var combined = new java.util.ArrayList<java.util.Map<String, byte[]>>();
                        for (int index = 0; index < sounds.size(); index++) {
                            final var files = new java.util.LinkedHashMap<>(sounds.get(index));
                            files.putAll(text.get(index));
                            combined.add(java.util.Map.copyOf(files));
                        }
                        packs = List.copyOf(combined);
                    } else packs = sounds;
                }
            } else packs = List.of();
        }
        final var library = BedrockResourceLibrary.soundLibrary(builtin == null ? null : builtin.library(), packs);
        if (GENERATION.get() == generation) snapshot = new Snapshot(generation, builtin, packs, library);
        return library;
    }

    private record Snapshot(long generation, BedrockBuiltinAssets.Contents builtin,
                            List<java.util.Map<String, byte[]>> packs, BedrockResourceLibrary library) {}

    record Caption(String key, String text) {}

    static Caption caption(final SoundPlaybackMessage.Play play, final String locale) throws IOException {
        final var resources = library();
        final var nativeSound = resources.soundDefinition(play.sound().name());
        if (nativeSound != null) {
            final String key = nativeSound.subtitle();
            return key.isEmpty() ? null : new Caption(key, resources.translate(key, locale));
        }
        if (play.fallback().isEmpty()) return null;
        final var mapped = Minecraft.getInstance().getSoundManager().getSoundEvent(Identifier.parse(play.fallback()));
        if (mapped == null || mapped.getSubtitle() == null) return null;
        final String text = mapped.getSubtitle().getString();
        return new Caption(text, text);
    }

    static BedrockBuiltinAssets.Contents.ResolvedSound resolve(final SoundPlaybackMessage.Play play) throws IOException {
        try {
            final var nativeSound = library().soundEvent(play.sound().name(), bound -> ThreadLocalRandom.current().nextInt(bound),
                    play.sound().volume(), play.sound().pitch(), false);
            if (nativeSound != null) return nativeSound;
        } catch (IOException unavailable) {
            if (play.fallback().isEmpty()) throw unavailable;
        }
        if (play.fallback().isEmpty()) return null;
        final var minecraft = Minecraft.getInstance();
        final var categories = SoundSource.values();
        final var category = play.category() >= 0 && play.category() < categories.length ? categories[play.category()] : SoundSource.MASTER;
        final var request = new SimpleSoundInstance(Identifier.parse(play.fallback()), category, 1, 1, RandomSource.create(),
                false, 0, SoundInstance.Attenuation.LINEAR, 0, 0, 0, false);
        final var definition = request.getOrResolve(minecraft.getSoundManager());
        final var sound = request.getSound();
        if (definition == null || sound == SoundManager.EMPTY_SOUND || sound == SoundManager.INTENTIONALLY_EMPTY_SOUND) return null;
        final byte[] bytes;
        try (var input = minecraft.getResourceManager().getResourceOrThrow(sound.getPath()).open()) {
            bytes = input.readNBytes(BedrockBuiltinAssets.MAX_FILE_BYTES + 1);
        }
        final var sample = new BedrockSoundEvent.Sample(sound.getPath().toString(), request.getVolume(), request.getPitch(),
                1, sound.shouldStream(), true, true, true);
        final var event = new BedrockSoundEvent(category.getName(), definition.getSubtitle() == null ? "" : definition.getSubtitle().getString(),
                1, sound.getAttenuationDistance(play.sound().volume()), false, List.of(sample));
        return new BedrockBuiltinAssets.Contents.ResolvedSound(event,
                event.select(_ -> 0, play.sound().volume(), play.sound().pitch(), false), BedrockSoundFile.read(bytes));
    }
}
