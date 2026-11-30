/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.appearance;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import com.viaversion.viafabricplus.bedrock.render.BedrockGeometry;
import com.viaversion.viafabricplus.bedrock.render.BedrockActorTint;
import net.raphimc.viabedrock.protocol.storage.ResourcePackStorage;
import org.cube.converter.model.impl.bedrock.BedrockGeometryModel;
import com.viaversion.viafabricplus.bedrock.render.BedrockActorMaterialDefinitions;
import com.viaversion.viafabricplus.bedrock.render.BedrockShaderEmission;

/** A native world appearance replaces Java only when its entire sampled draw is supported. */
public final class BedrockWorldActorAppearance {
    private final Map<String, BufferedImage> images = new java.util.HashMap<>();
    private final Map<String, BufferedImage> tintedImages = new java.util.HashMap<>();
    private final ResourcePackStorage packs;
    private final BedrockActorAnimation graph;
    private final org.cube.converter.data.bedrock.BedrockEntityData definition;
    private final BedrockActorMaterialDefinitions materials;

    public BedrockWorldActorAppearance(final BedrockEntityResources.Definition resources, final String identifier) throws IOException {
        final var packs = resources.packs();
        this.packs = packs;
        this.definition = packs.getEntities().get(identifier).entityData();
        this.graph = resources.animation();
        this.materials = BedrockActorMaterialDefinitions.load(packs);
    }

    public Playback playback() { return new Playback(); }

    public final class Playback {
        private final BedrockActorAnimation.Playback animation = graph.playback();
        private final BedrockPlayerControllers controllers = new BedrockPlayerControllers(definition,
                packs.getRenderControllers().renderControllers(), Map.of(), graph.controllerColors());

        private BedrockActorTint tint;
        private BedrockActorTint secondaryTint;
        private List<Draw> draws;

        public void colors(final net.raphimc.viabedrock.api.model.NativeActorMessage.Colors colors) {
            this.tint = BedrockActorTint.palette(colors).orElse(null);
            this.secondaryTint = BedrockActorTint.secondary(colors).orElse(null);
        }

        public void commands(final net.raphimc.viabedrock.api.model.NativeAnimationControllers commands) { this.animation.commands(commands); }

        private String unsupported;

        /** Why the latest selection cannot draw natively, or null when it can. */
        public String unsupported() { return this.unsupported; }

        private List<Draw> unsupported(final String reason) {
            this.unsupported = reason;
            return null;
        }

        /** Why the latest sample cannot draw natively: the queries it read without a value, or empty when none are missing. */
        public List<String> missingQueries() { return this.animation.missingQueries(); }

        public Frame sample(final float seconds, final BedrockActorAnimation.Frame input, final boolean emit) throws IOException {
            return this.sample(seconds, input, emit, true);
        }

        /**
         * Samples animation state, sounds and particles. Without {@code select}, an actor that already has a
         * selection keeps its last draws: render controllers only choose what is drawn, and they cost more
         * than the animation itself, so an actor outside the view does not need them every frame.
         */
        public Frame sample(final float seconds, final BedrockActorAnimation.Frame input, final boolean emit,
                            final boolean select) throws IOException {
            final List<BedrockActorAnimation.SoundCue> sounds = new ArrayList<>();
            final List<BedrockActorAnimation.ParticleCue> particles = new ArrayList<>();
            final var pose = this.animation.sample(seconds, input, emit, sounds::add, particles::add);
            final var draws = select || this.draws == null ? this.select() : this.draws;
            final var scale = this.animation.scale();
            if (!this.animation.hasCompleteQueries() || draws == null) return null;
            return new Frame(pose, scale, draws, List.copyOf(sounds), List.copyOf(particles));
        }

        /** Selects draws from the most recently sampled animation state, or null when a draw is unsupported. */
        public List<Draw> select() throws IOException {
            this.draws = null;
            this.unsupported = null;
            final var selection = this.animation.renderControllers(this.controllers);
            if (selection.surfaces().isEmpty()) return this.unsupported("no render controller surface");
            final List<Draw> draws = new ArrayList<>();
            for (final var surface : selection.surfaces()) {
                final var geometry = packs.getModels().entityModels().get(surface.geometry());
                if (geometry == null) return this.unsupported("missing geometry " + surface.geometry());
                for (final var group : BedrockGeometry.partitionMaterials(geometry, Map.of(), surface.materials()).entrySet()) {
                    final var tint = BedrockActorTint.combine(this.tint, surface.color());
                    final var material = materials.material(group.getKey(), tint, this.secondaryTint).orElse(null);
                    if (material == null) return this.unsupported("unsupported material " + group.getKey());
                    // Pack shaders replace the native compose and cannot sample the extra layers yet.
                    if ((material.multitexture() || material.multiplicativeTint()) && BedrockShaderEmission.shadersActive())
                        return this.unsupported("shader pack multitexture");
                    if (surface.textures().size() < material.textureCount())
                        return this.unsupported("material " + group.getKey() + " needs " + material.textureCount() + " textures");
                    final List<BufferedImage> textures = new ArrayList<>();
                    final List<String> textureKeys = new ArrayList<>();
                    for (int slot = 0; slot < material.textureCount(); slot++) {
                        final String path = surface.textures().get(slot);
                        BufferedImage image = images.get(path);
                        if (image == null) for (final var pack : packs.getPackStackTopToBottom()) {
                            final var found = pack.content().getShortnameImage(path);
                            if (found != null) { image = found.getImage(); images.put(path, image); break; }
                        }
                        if (image == null) return this.unsupported("missing texture " + path);
                        String textureKey = path;
                        if (material.multiplicativeTint() && slot == 1 && this.secondaryTint != null) {
                            image = this.tinted(path, image, this.secondaryTint);
                            textureKey = path + "#" + Math.round(this.secondaryTint.red() * 255F)
                                    + "_" + Math.round(this.secondaryTint.green() * 255F)
                                    + "_" + Math.round(this.secondaryTint.blue() * 255F);
                        }
                        textures.add(image);
                        textureKeys.add(textureKey);
                    }
                    draws.add(new Draw(surface, geometry, List.copyOf(textures), material, group.getValue(),
                            List.copyOf(textureKeys), material.colorMask() || material.secondTexture() ? tint : null));
                }
            }
            this.draws = List.copyOf(draws);
            return this.draws;
        }

        private BufferedImage tinted(final String path, final BufferedImage source, final BedrockActorTint tint) {
            final String key = path + "#" + Math.round(tint.red() * 255F) + "_"
                    + Math.round(tint.green() * 255F) + "_" + Math.round(tint.blue() * 255F);
            return tintedImages.computeIfAbsent(key, _ -> tint.apply(source));
        }
    }

    public record Frame(Map<String, BedrockBoneAnimation.Transform> pose, BedrockBoneAnimation.Vector scale,
                        List<Draw> draws, List<BedrockActorAnimation.SoundCue> sounds,
                        List<BedrockActorAnimation.ParticleCue> particles) {
        public Frame withDraws(final List<Draw> draws) {
            return new Frame(this.pose, this.scale, draws, this.sounds, this.particles);
        }
    }
    public record Draw(BedrockPlayerControllers.Surface surface, BedrockGeometryModel geometry,
                       List<BufferedImage> images, BedrockActorMaterialDefinitions.Material material, Set<String> bones,
                       List<String> textureKeys, BedrockActorTint tint) {}
}
