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
import com.viaversion.viafabricplus.bedrock.json.GsonTrees;
import com.google.common.base.Ascii;
import com.google.common.collect.MapMaker;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.WeakHashMap;
import java.util.function.Consumer;
import java.util.function.Supplier;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.regex.Pattern;
import net.minecraft.world.phys.Vec3;
import net.raphimc.viabedrock.protocol.storage.ResourcePackStorage;
import net.raphimc.viabedrock.api.model.NativeAnimationControllers;
import org.cube.converter.data.bedrock.BedrockEntityOptions;
import org.cube.converter.data.bedrock.BedrockEntityData.Scripts;
import org.redlance.mocha.runtime.value.MutableObjectBinding;
import org.redlance.mocha.runtime.value.Value;

/** A resource-defined actor graph with shared variables and independent playback clocks. */
public final class BedrockActorAnimation {
    // Values contain parsed resources only. They must not retain their weak storage keys.
    private static final Map<ResourcePackStorage, ServerResources> SERVER_RESOURCES = new WeakHashMap<>();
    private static final Map<ResourcePackStorage, Map<String, JsonObject>> ATTACHABLE_DESCRIPTIONS = new WeakHashMap<>();

    record ServerResources(Map<String, JsonObject> animations,
                                   Map<String, ControllerResource> controllers,
                                   BedrockResourceLibrary effects) {
    }

    private static ServerResources serverResources(final ResourcePackStorage packs) throws IOException {
        synchronized (SERVER_RESOURCES) {
            final ServerResources cached = SERVER_RESOURCES.get(packs);
            if (cached != null) return cached;
        }
        final BedrockResourceLibrary builtin = BedrockBuiltinAssets.load().library().forVersion(packs.getBaseGameVersion());
        final ServerResources inherited = builtin.animationResources();
        final Map<String, JsonObject> animations = new LinkedHashMap<>(inherited.animations());
        final Map<String, ControllerResource> controllers = new LinkedHashMap<>(inherited.controllers());
        // Accepted files keep their established override order, including repeated identifiers in one pack.
        for (final var pack : packs.getPackStackBottomToTop()) {
            for (final String folder : List.of("animations/", "animation_controllers/")) {
                for (final String path : pack.content().getFilesDeep(folder, ".json")) {
                    final JsonObject document = builtin.document(path, pack.content().get(path));
                    final String field = folder.equals("animations/") ? "animations" : "animation_controllers";
                    final JsonObject definitions = document.getAsJsonObject(field);
                    if (definitions == null) continue;
                    final boolean deferred = deferredEntry(document.has("format_version")
                            ? document.get("format_version").getAsString() : "1.10.0");
                    for (final var entry : definitions.entrySet()) {
                        if (field.equals("animations")) animations.put(Ascii.toLowerCase(entry.getKey()), entry.getValue().getAsJsonObject());
                        else controllers.put(entry.getKey(), new ControllerResource(entry.getValue().getAsJsonObject(), deferred));
                    }
                }
            }
        }
        final ServerResources resources = new ServerResources(Map.copyOf(animations), Map.copyOf(controllers),
                BedrockResourceLibrary.serverActors(builtin, packs));
        synchronized (SERVER_RESOURCES) {
            final ServerResources existing = SERVER_RESOURCES.putIfAbsent(packs, resources);
            return existing == null ? resources : existing;
        }
    }

    static ServerResources loadAnimations(final BedrockResourceLibrary library) throws IOException {
        final Map<String, JsonObject> animations = new LinkedHashMap<>();
        final Map<String, ControllerResource> controllers = new LinkedHashMap<>();
        library.definitions("animations", "animations")
                .forEach((name, resource) -> animations.put(name, resource.value()));
        for (final var entry : library.definitions("animation_controllers", "animation_controllers").entrySet()) {
            final var resource = entry.getValue();
            controllers.put(entry.getKey(), new ControllerResource(resource.value(), deferredEntry(resource.formatVersion())));
        }
        return new ServerResources(Map.copyOf(animations), Map.copyOf(controllers), library);
    }

    record RenderControllers(Map<String, JsonObject> definitions, Map<String, BedrockControllerColor> colors) {
        static final RenderControllers EMPTY = new RenderControllers(Map.of(), Map.of());

        static RenderControllers load(final BedrockResourceLibrary library) throws IOException {
            final Map<String, JsonObject> definitions = new LinkedHashMap<>();
            final Map<String, BedrockControllerColor> colors = new LinkedHashMap<>();
            library.definitions("render_controllers", "render_controllers").forEach((name, resource) -> {
                final JsonObject definition = resource.value();
                definitions.put(name, definition);
                if (definition.get("color") instanceof JsonObject color) colors.put(name, BedrockControllerColor.read(color));
            });
            return new RenderControllers(Map.copyOf(definitions), Map.copyOf(colors));
        }
    }

    /** Resolve the shared server graph before the first custom entity is drawn. */
    public static void prepareServerEntities(final ResourcePackStorage packs) throws IOException {
        for (final var pack : packs.getPackStackBottomToTop()) {
            if (packs.isServerPack(pack) && !pack.content().getFilesDeep("entity/", ".json").isEmpty()) {
                serverResources(packs).effects().renderControllers();
                return;
            }
        }
    }

    public static BedrockActorAnimation serverPlayer(final ResourcePackStorage packs) throws IOException {
        return serverEntity(packs, "minecraft:player");
    }

    public static BedrockActorAnimation serverPlayer(final ResourcePackStorage packs, final BedrockClassicOptions options) throws IOException {
        final var resources = serverResources(packs);
        final var definition = packs.getEntities().getDescription("minecraft:player");
        return definition == null ? null : new BedrockActorAnimation(
                GsonTrees.toMinecraft(definition).getAsJsonObject(), options.animations(),
                resources.animations(), resources.controllers(), resources.effects());
    }

    public static BedrockActorAnimation serverAttachable(final ResourcePackStorage packs, final String identifier) throws IOException {
        final JsonObject description = attachableDescriptions(packs).get(identifier);
        return description == null ? null : serverActor(packs, description);
    }

    public static BedrockActorAnimation serverEntity(final ResourcePackStorage packs,
                                                     final String identifier) throws IOException {
        final var effective = packs.getEntities().getDescription(identifier);
        return effective == null ? null : serverActor(packs, GsonTrees.toMinecraft(effective).getAsJsonObject());
    }

    /** Runs on the equipment preparation worker before the immutable storage is published. */
    static void prepareEquipment(final ResourcePackStorage packs) throws IOException {
        attachableDescriptions(packs);
        serverResources(packs);
    }

    private static Map<String, JsonObject> attachableDescriptions(final ResourcePackStorage packs) throws IOException {
        synchronized (ATTACHABLE_DESCRIPTIONS) {
            final var cached = ATTACHABLE_DESCRIPTIONS.get(packs);
            if (cached != null) return cached;
        }
        final Map<String, JsonObject> descriptions = new LinkedHashMap<>();
        try {
            for (final var pack : packs.getPackStackBottomToTop()) {
                for (final String path : pack.content().getFilesDeep("attachables/", ".json")) {
                    final JsonObject document = JsonParser.parseString(pack.content().getString(path)).getAsJsonObject();
                    final JsonObject attachable = document.getAsJsonObject("minecraft:attachable");
                    if (attachable == null) continue;
                    final JsonObject description = attachable.getAsJsonObject("description");
                    descriptions.put(description.get("identifier").getAsString(), description);
                }
            }
        } catch (RuntimeException invalid) {
            throw new IOException("Invalid server attachable animation description", invalid);
        }
        final var resolved = Map.copyOf(descriptions);
        synchronized (ATTACHABLE_DESCRIPTIONS) {
            final var existing = ATTACHABLE_DESCRIPTIONS.putIfAbsent(packs, resolved);
            return existing == null ? resolved : existing;
        }
    }

    private static BedrockActorAnimation serverActor(final ResourcePackStorage packs, final JsonObject entity) throws IOException {
        try {
            final ServerResources resources = serverResources(packs);
            return new BedrockActorAnimation(entity, Map.of(), resources.animations(), resources.controllers(), resources.effects());
        } catch (RuntimeException invalid) {
            throw new IOException("Invalid server actor animation graph", invalid);
        }
    }

    @FunctionalInterface
    public interface Query {
        Object evaluate(List<Object> arguments);
    }

    public static final class ParentSetup {
        private final BedrockMolang.Program program;
        private final Map<String, Object> context;
        public ParentSetup(final List<String> expressions, final Map<String, Object> context) throws IOException {
            this.program = BedrockMolang.Program.script(expressions);
            this.context = Map.copyOf(context);
        }
    }

    public record Frame(Map<String, Object> queries, Map<String, ?> variables, Map<String, Object> context,
                        List<ParentSetup> parentSetup) {
        public Frame(final Map<String, Object> queries, final Map<String, ?> variables, final Map<String, Object> context) {
            this(queries, variables, context, List.of());
        }
        public Frame withParentSetup(final List<ParentSetup> setup) { return new Frame(this.queries, this.variables, this.context, setup); }
        public Frame(final Map<String, Object> queries, final Map<String, ?> variables) {
            this(queries, variables, Map.of());
        }
        public Frame {
            queries = BedrockQueryLayer.frozen(queries) ? queries : Map.copyOf(queries);
            variables = Map.copyOf(variables);
            context = BedrockQueryLayer.frozen(context) ? context : Map.copyOf(context);
            parentSetup = List.copyOf(parentSetup);
        }
    }

    private final Map<String, JsonObject> animationDefinitions;
    private final Map<String, ControllerResource> controllerDefinitions;
    private final Map<String, String> aliases;
    private final Map<String, String> soundAliases;
    private final Map<String, String> particleAliases;
    private final BedrockResourceLibrary resources;
    private final Map<String, BedrockBoneAnimation> animations;
    private final Map<String, Controller> controllers;
    private final List<BedrockMolang.Program> initialize, preAnimation;
    private final List<Reference> roots;
    private final BedrockActorVisibility visibility;
    private final BedrockActorScale scale;
    private final String offscreenBones, offscreenEffects;
    private final Map<String, MutableObjectBinding> boneBounds;
    private final Map<String, BedrockControllerColor> controllerColors;

    private BedrockActorAnimation(
            final JsonObject entity, final Map<String, String> overrides,
            final Map<String, JsonObject> animationDefinitions,
            final Map<String, ControllerResource> controllerDefinitions,
            final BedrockResourceLibrary resources) throws IOException {
        this.resources = resources;
        this.boneBounds = boneBounds(entity, resources);
        this.animationDefinitions = Map.copyOf(animationDefinitions);
        this.controllerDefinitions = Map.copyOf(controllerDefinitions);
        final RenderControllers render = resources == null ? RenderControllers.EMPTY : resources.renderControllers();
        this.visibility = BedrockActorVisibility.read(entity, render.definitions());
        this.controllerColors = render.colors();
        final var description = GsonTrees.toViaVersion(entity).getAsJsonObject();
        final var options = BedrockEntityOptions.parse(description);
        this.soundAliases = checkedAliases(options.soundEffects(), "sound");
        this.particleAliases = checkedAliases(options.particleEffects(), "particle");
        final Map<String, String> aliases = new LinkedHashMap<>();
        final JsonObject declaredAnimations = entity.getAsJsonObject("animations");
        if (declaredAnimations != null) {
            declaredAnimations.entrySet()
                    .forEach(entry -> aliases.put(entry.getKey(), entry.getValue().getAsString()));
        }
        final List<Reference> legacy = new ArrayList<>();
        if (entity.has("animation_controllers")) {
            for (final JsonElement declaration : entity.getAsJsonArray("animation_controllers")) {
                for (final var entry : declaration.getAsJsonObject().entrySet()) {
                    legacy.add(new Reference(entry.getValue().getAsString(), BedrockMolang.Program.parse(null, 1), true));
                }
            }
        }
        aliases.putAll(overrides);
        this.aliases = Map.copyOf(aliases);
        final JsonObject scripts = entity.getAsJsonObject("scripts");
        final var authored = description.getAsJsonObject("scripts");
        // A scalar initializer is also valid in the runtime. Compile it from the original tree.
        if (authored != null) authored.remove("initialize");
        final Scripts parsed = authored == null ? Scripts.emptyScript() : Scripts.parse(authored);
        this.offscreenBones = parsed.shouldUpdateBonesAndEffectsOffscreen();
        this.offscreenEffects = parsed.shouldUpdateEffectsOffscreen();
        this.scale = BedrockActorScale.read(parsed.scale(), authored != null && authored.has("scale"));
        this.initialize = programs(scripts == null ? null : scripts.get("initialize"));
        this.preAnimation = scriptLines(parsed.pre_animation());
        legacy.addAll(references(scripts == null ? null : scripts.get("animate")));
        if (legacy.size() > 256) throw new IOException("Too many actor animation roots");
        this.roots = List.copyOf(legacy);
        this.animations = new LinkedHashMap<>();
        this.controllers = new LinkedHashMap<>();
        for (final Reference root : this.roots)
            this.resolve(
                    root.name, animationDefinitions, controllerDefinitions, new HashSet<>(), 0, root.direct);
    }

    /** Resolves the default geometry's rest-pose bone bounds once per appearance. */
    private static Map<String, MutableObjectBinding> boneBounds(final JsonObject entity,
                                                               final BedrockResourceLibrary resources) {
        if (resources == null || !(entity.get("geometry") instanceof JsonObject geometries) || geometries.isEmpty())
            return Map.of();
        final JsonElement selected = geometries.has("default") ? geometries.get("default")
                : geometries.entrySet().iterator().next().getValue();
        if (!selected.isJsonPrimitive() || !selected.getAsJsonPrimitive().isString()) return Map.of();
        final String name = selected.getAsString();
        if (name.isEmpty()) return Map.of();
        final JsonObject model;
        try {
            model = resources.model(name);
        } catch (IOException invalid) {
            return Map.of();
        }
        if (model == null) return Map.of();
        if (model.get("minecraft:geometry") instanceof JsonArray geometriesArray) {
            if (geometriesArray.isEmpty() || !geometriesArray.get(0).isJsonObject()) return Map.of();
            return BedrockBoneBounds.read(geometriesArray.get(0).getAsJsonObject());
        }
        return model.get(name) instanceof JsonObject geometry ? BedrockBoneBounds.read(geometry) : Map.of();
    }

    /** Per-controller tint expressions, keyed by render controller identifier. */
    Map<String, BedrockControllerColor> controllerColors() {
        return this.controllerColors;
    }

    static BedrockActorAnimation read(
            final BedrockResourceLibrary library, final BedrockClassicOptions options)
            throws IOException {
        try {
            return read(
                    library.entity("minecraft:player").getAsJsonObject("description"),
                    options.animations(), library);
        } catch (RuntimeException invalid) {
            throw new IOException("Invalid actor animation library", invalid);
        }
    }

    static BedrockActorAnimation read(final JsonObject entity, final Map<String, String> overrides,
                                     final BedrockResourceLibrary library) throws IOException {
        final ServerResources resources = library.animationResources();
        return new BedrockActorAnimation(entity, overrides, resources.animations(), resources.controllers(), library);
    }

    static BedrockActorAnimation read(
            final JsonObject entity,
            final Map<String, String> overrides,
            final JsonObject animations,
            final JsonObject controllers,
            final String controllerFormat)
            throws IOException {
        final Map<String, JsonObject> animationDefinitions = new LinkedHashMap<>();
        final Map<String, ControllerResource> controllerDefinitions = new LinkedHashMap<>();
        final boolean deferred = deferredEntry(controllerFormat);
        animations
                .entrySet()
                .forEach(
                        entry ->
                                animationDefinitions.put(
                                        Ascii.toLowerCase(entry.getKey()), entry.getValue().getAsJsonObject()));
        controllers
                .entrySet()
                .forEach(
                        entry ->
                                controllerDefinitions.put(
                                        entry.getKey(),
                                        new ControllerResource(
                                                entry.getValue().getAsJsonObject(), deferred)));
        return new BedrockActorAnimation(
                entity, overrides, animationDefinitions, controllerDefinitions, null);
    }

    private void resolve(
            final String alias,
            final Map<String, JsonObject> animations,
            final Map<String, ControllerResource> controllers,
            final Set<String> chain,
            final int depth, final boolean direct)
            throws IOException {
        final String name = direct ? alias : this.aliases.get(alias);
        // Matching vanilla controllers retain references to aliases removed by newer entities.
        if (name == null || name.isEmpty()) return;
        if (depth > 32 || !chain.add(name))
            throw new IOException("Cyclic actor animation controller");
        if (name.startsWith("controller.animation.") || controllers.containsKey(name)) {
            if (!this.controllers.containsKey(name)) {
                final ControllerResource resource = controllers.get(name);
                if (resource != null) {
                    final Controller controller = parsed(resource.deferredEntry ? DEFERRED_CONTROLLERS : CONTROLLERS,
                            resource.definition, definition -> Controller.read(definition, resource.deferredEntry));
                    for (final State state : controller.states.values())
                        for (final Reference reference : state.animations)
                            this.resolve(reference.name, animations, controllers, chain, depth + 1, reference.direct);
                    this.controllers.put(name, controller);
                }
            }
        } else if (!this.animations.containsKey(name)) {
            final JsonObject definition = animations.get(name);
            if (definition != null)
                this.animations.put(name, parsed(ANIMATIONS, definition, BedrockBoneAnimation::parse));
        }
        chain.remove(name);
    }

    public boolean hasEffects() { return !this.soundAliases.isEmpty() || !this.particleAliases.isEmpty(); }

    public Playback playback() {
        return new Playback();
    }

    /** A resolved actor alias. The locator remains authored data for the position resolver. */
    public final class SoundCue {
        private final String event, locator;

        private SoundCue(final String event, final String locator) {
            this.event = event;
            this.locator = locator;
        }

        public String event() { return this.event; }
        public String locator() { return this.locator; }

        public void play(final Vec3 position) {
            if (resources != null) BedrockSoundPlayback.play(resources, this.event, position);
        }
    }

    /** A particle alias with emitter-local initialization and an immutable event declaration. */
    public final class ParticleCue {
        private final String event;
        private final BedrockAnimationParticle declaration;
        private final BedrockMolang environment;
        private ParticleCue(final String event, final BedrockAnimationParticle declaration, final BedrockMolang environment) {
            this.event = event;
            this.declaration = declaration;
            this.environment = environment;
        }
        public String event() { return this.event; }
        public String locator() { return this.declaration.locator(); }
        public boolean attached() { return this.declaration.attached(); }
        public void play(final Vec3 position,
                         final Supplier<BedrockParticleAttachment> attachment) {
            if (resources != null) BedrockParticlePlayback.play(resources, this.event, this.environment,
                    this.declaration.initialization(), position, attachment);
        }
    }

    public static final class PartVisibility {
        private final BedrockBonePattern pattern;
        private final boolean visible;

        public PartVisibility(final Pattern pattern, final boolean visible) {
            this(new BedrockBonePattern(pattern), visible);
        }

        public PartVisibility(final BedrockBonePattern pattern, final boolean visible) {
            this.pattern = pattern;
            this.visible = visible;
        }

        public Pattern pattern() {
            return this.pattern.exact();
        }

        public boolean visible() {
            return this.visible;
        }

        public boolean matches(final String bone, final boolean humanoidNames) {
            return this.pattern.matches(bone, humanoidNames);
        }

        @Override
        public boolean equals(final Object other) {
            return other instanceof PartVisibility value
                    && this.pattern().equals(value.pattern()) && this.visible == value.visible;
        }

        @Override
        public int hashCode() {
            return 31 * this.pattern().hashCode() + Boolean.hashCode(this.visible);
        }

        @Override
        public String toString() {
            return "PartVisibility[pattern=" + this.pattern() + ", visible=" + this.visible + "]";
        }
    }

    public record Layer(String controller, String geometry) {}

    public record Visibility(boolean specified, List<List<PartVisibility>> controllers) {
        public static final Visibility UNSPECIFIED = new Visibility(false, List.of());

        public Visibility {
            controllers = controllers.stream().map(List::copyOf).toList();
        }

        public boolean visible(final String bone) {
            return this.visible(bone, false);
        }

        public boolean visible(final String bone, final boolean humanoidNames) {
            if (!this.specified) return true;
            for (final List<PartVisibility> controller : this.controllers) {
                boolean visible = true;
                for (final PartVisibility part : controller)
                    if (part.matches(bone, humanoidNames)) visible = part.visible;
                if (visible) return true;
            }
            return false;
        }
    }

    public final class Playback {
        private BedrockMolang molang = new BedrockMolang();
        private List<Active> active;
        private NativeAnimationControllers commandSource;
        private long commandRevision;
        private final Map<String, Active> commandSlots = new LinkedHashMap<>();
        private final Map<String, Long> selections = new HashMap<>();
        private StatePlayback queryState;
        private float previousTime = Float.NaN;

        /** Skip elapsed time while the renderer omits this actor entirely. */
        public void suspend() {
            this.previousTime = Float.NaN;
        }
        private float delta;
        private int allocated;
        private Map<String, BedrockBoneAnimation.Transform> pose = Map.of();
        private boolean eventsEnabled;
        /** Queries that read this playback's current state, created once instead of once per frame. */
        private final Map<String, Object> playbackQueries = Map.of(
                "state_time", (Query) _ -> this.queryState == null ? 0F : this.queryState.time,
                "all_animations_finished", (Query) _ -> this.queryState != null && this.queryState.allFinished(),
                "any_animation_finished", (Query) _ -> this.queryState != null && this.queryState.anyFinished(),
                "bone_aabb", (Query) arguments -> {
                    if (arguments.size() != 1 || !(arguments.getFirst() instanceof String bone)) return 0F;
                    final var bounds = BedrockActorAnimation.this.boneBounds.get(bone.toLowerCase(Locale.ROOT));
                    return bounds == null ? 0F : bounds;
                });
        private Consumer<SoundCue> soundOutput;
        private Consumer<ParticleCue> particleOutput;
        private final Map<String, BedrockMolang.Program> expressions = new LinkedHashMap<>(16, 0.75F, true) {
            @Override
            protected boolean removeEldestEntry(final Map.Entry<String, BedrockMolang.Program> eldest) {
                return this.size() > 256;
            }
        };

        /** Supplies retained commands for this actor lifetime, independently for each perspective. */
        /** Whether this playback has sampled once. A first sample builds its controllers and may resolve graph entries. */
        public boolean started() {
            return this.active != null;
        }

        /**
         * Resolves changed native commands now. Resolution can add entries to the graph that every actor of the type
         * shares, so a sample that runs on a worker thread must not be the first to see a change.
         */
        public void prepareCommands() {
            if (this.active != null) this.updateCommands();
        }

        public void commands(final NativeAnimationControllers source) {
            if (this.commandSource == source) return;
            if (this.commandSource != null) {
                this.molang = new BedrockMolang();
                this.active = null;
                this.previousTime = Float.NaN;
                this.allocated = 0;
                this.commandSlots.clear();
                this.selections.clear();
            }
            this.commandSource = source;
            this.commandRevision = 0;
        }

        private Reference commandReference(final String alias) throws IOException {
            resolve(alias, animationDefinitions, controllerDefinitions, new HashSet<>(), 0, false);
            final String mapped = aliases.get(alias);
            if (mapped != null && (animations.containsKey(mapped) || controllers.containsKey(mapped)))
                return new Reference(alias, BedrockMolang.Program.parse(null, 1));
            resolve(alias, animationDefinitions, controllerDefinitions, new HashSet<>(), 0, true);
            return animations.containsKey(alias) || controllers.containsKey(alias)
                    ? new Reference(alias, BedrockMolang.Program.parse(null, 1), true) : null;
        }

        private Active commandSlot(final String name, final String initial) throws IOException {
            final Active existing = this.commandSlots.get(name);
            if (existing != null) return existing;
            for (final Active root : this.active) {
                if (root.reference.name.equals(name)) {
                    if (!root.controllerReference || root.controller == null) return null;
                    this.commandSlots.put(name, root);
                    return root;
                }
            }
            Controller controller = new Controller(initial, Map.of(), Set.of(), true);
            if (aliases.containsKey(name)) {
                final Reference reference = this.commandReference(name);
                if (reference != null) {
                    final Controller declared = controllers.get(aliases.get(name));
                    if (declared == null) return null;
                    controller = declared;
                }
            }
            final Active slot = new Active(new Reference(name, BedrockMolang.Program.parse(null, 1)),
                    true, null, controller);
            this.commandSlots.put(name, slot);
            return slot;
        }

        private void updateCommands() {
            if (this.commandSource == null) return;
            final var snapshot = this.commandSource.snapshot();
            if (snapshot.revision() == this.commandRevision) return;
            this.commandRevision = snapshot.revision();
            final List<CommandController> resolved = new ArrayList<>();
            for (final var controller : snapshot.controllers().entrySet()) {
                final List<CommandState> states = new ArrayList<>();
                for (final var entry : controller.getValue().entrySet()) {
                    if (entry.getValue().firstCommand() == 0) continue;
                    try {
                        final Reference animation = this.commandReference(entry.getKey());
                        // Native contexts ignore a command whose animation resource cannot resolve.
                        if (animation != null) states.add(new CommandState(entry.getKey(), entry.getValue(), animation));
                    } catch (IOException invalid) {
                        this.invalidCommand(entry.getKey(), invalid);
                    }
                }
                states.sort(Comparator.comparingLong(state -> state.definition.firstCommand()));
                if (!states.isEmpty()) resolved.add(new CommandController(controller.getKey(), states));
            }
            // An unavailable animation must not reserve a controller's position in the native update order.
            resolved.sort(Comparator.comparingLong(controller -> controller.states.getFirst().definition.firstCommand()));
            for (final CommandController controller : resolved) {
                Active slot = null;
                String selected = null;
                long selection = this.selections.getOrDefault(controller.name, 0L);
                for (final CommandState entry : controller.states) {
                    final var definition = entry.definition;
                    try {
                        if (slot == null) slot = this.commandSlot(controller.name, entry.name);
                        if (slot == null) break;
                        final StatePlayback state = slot.state(entry.name);
                        state.bind(entry.animation);
                        for (final String next : definition.nextStates()) {
                            final StatePlayback target = slot.state(next);
                            final Reference child = this.commandReference(next);
                            if (child != null) target.bind(child);
                        }
                        state.command(definition);
                        if (definition.selection() > selection) {
                            selected = entry.name;
                            selection = definition.selection();
                        }
                    } catch (IOException invalid) {
                        this.invalidCommand(entry.name, invalid);
                    }
                }
                if (slot != null && selected != null) {
                    slot.pending = slot.state(selected);
                    this.selections.put(controller.name, selection);
                }
            }
        }

        private void invalidCommand(final String animation, final IOException invalid) {
            Logger.getLogger(BedrockActorAnimation.class.getName()).log(
                    Level.WARNING, "Invalid server actor animation " + animation, invalid);
        }

        private record CommandState(String name, NativeAnimationControllers.State definition, Reference animation) {}
        private record CommandController(String name, List<CommandState> states) {}

        /** Evaluates a render expression in the variables left by the sampled actor graph. */
        public float expression(final String source, final float fallback) {
            try {
                BedrockMolang.Program program = this.expressions.get(source);
                if (program == null) {
                    program = BedrockMolang.Program.parse(new JsonPrimitive(source), fallback);
                    this.expressions.put(source, program);
                }
                return this.molang.evaluate(program, fallback);
            } catch (IOException invalid) {
                return fallback;
            }
        }

        public Map<String, BedrockBoneAnimation.Transform> sample(
                final float time, final Frame input) {
            return this.sample(time, input, true, null);
        }

        public Map<String, BedrockBoneAnimation.Transform> sample(
                final float time, final Frame input, final boolean eventsEnabled,
                final Consumer<SoundCue> soundOutput) {
            return this.sample(time, input, eventsEnabled, soundOutput, null);
        }

        public Map<String, BedrockBoneAnimation.Transform> sample(
                final float time, final Frame input, final boolean eventsEnabled,
                final Consumer<SoundCue> soundOutput, final Consumer<ParticleCue> particleOutput) {
            return this.sample(time, input, eventsEnabled, soundOutput, particleOutput, false);
        }

        /** Hidden actors can keep effects running without replacing their last visible bone pose. */
        public Map<String, BedrockBoneAnimation.Transform> sample(
                final float time, final Frame input, final boolean eventsEnabled,
                final Consumer<SoundCue> soundOutput, final Consumer<ParticleCue> particleOutput,
                final boolean offscreen) {
            if (!Float.isFinite(time)) return Map.of();
            if (time == this.previousTime) return this.pose;
            this.eventsEnabled = eventsEnabled;
            this.soundOutput = soundOutput;
            this.particleOutput = particleOutput;
            if (time < this.previousTime) {
                this.molang = new BedrockMolang();
                this.active = null;
                this.allocated = 0;
                this.commandSlots.clear();
                this.selections.clear();
                this.commandRevision = 0;
            }
            this.delta = this.active == null || Float.isNaN(this.previousTime) ? 0 : Math.max(0, time - this.previousTime);
            this.previousTime = time;
            this.queryState = null;
            final Map<String, Object> queries = BedrockQueryLayer.of(input.queries, this.playbackQueries);
            this.molang.resetQueries(queries, 0, time, this.delta);
            this.molang.context(input.context());
            if (this.active == null) {
                this.active = this.create(roots);
                this.run(initialize);
            }
            this.molang.variables(input.variables);
            final boolean bones = !offscreen || offscreenBones != null && this.expression(offscreenBones, 0) != 0;
            if (!bones && (offscreenEffects == null || this.expression(offscreenEffects, 0) == 0)) return this.pose;
            this.updateCommands();
            this.run(preAnimation);
            for (final var setup : input.parentSetup()) {
                this.molang.context(setup.context);
                this.molang.value(setup.program);
            }
            this.molang.context(input.context());
            final Map<String, BedrockBoneAnimation.Transform> result = new LinkedHashMap<>();
            for (final Active value : this.active) value.apply(time, 1, queries, result);
            for (final Active value : this.commandSlots.values())
                if (!this.active.contains(value)) value.apply(time, 1, queries, result);
            if (bones) this.pose = Map.copyOf(result);
            return this.pose;
        }

        /** Runs attachable setup in the parent actor's variable scope. */
        public void parentSetup(final List<String> expressions, final Map<String, Object> context) throws IOException {
            this.molang.context(context);
            this.molang.value(BedrockMolang.Program.script(expressions));
        }

        private void sound(final BedrockAnimationSound sound) {
            if (this.soundOutput == null) return;
            final SoundCue cue = this.soundCue(sound);
            if (cue != null) this.soundOutput.accept(cue);
        }

        private void particle(final BedrockAnimationParticle.Cue declaration) {
            if (this.particleOutput == null) return;
            final var cue = this.particleCue(declaration);
            if (cue != null) this.particleOutput.accept(cue);
        }

        public ParticleCue particleCue(final BedrockAnimationParticle.Cue cue) {
            final BedrockAnimationParticle declaration = cue.declaration;
            final String event = particleAliases.get(declaration.effect());
            return event == null || event.isEmpty() ? null : new ParticleCue(event, declaration, cue.environment);
        }

        /** Creates another perspective without sharing animation clocks or variables. */
        public Playback fork() {
            return new Playback();
        }

        public boolean hasCompleteQueries() { return this.molang.hasCompleteQueries(); }

        /** The queries the latest sample read without a supplied value, sorted for diagnostics. */
        public List<String> missingQueries() { return this.molang.missingQueries(); }

        /** The variables this actor's scripts hold after its latest sample, as attachables read them. */
        public Value variables() { return this.molang.variablesSnapshot(); }

        /** Uses the variables left by the sampled graph, without rerunning actor scripts. */
        public Visibility visibility() {
            return BedrockActorAnimation.this.visibility.sample(this.molang);
        }

        public Visibility visibility(final List<Layer> layers) {
            return BedrockActorAnimation.this.visibility.sample(this.molang, layers);
        }

        /** Resolves complete render-controller draws in this perspective's sampled variable scope. */
        public BedrockPlayerControllers.Selection renderControllers(final BedrockPlayerControllers controllers) throws IOException {
            return controllers.select(this.molang, true);
        }

        /** Resolves bone bindings in the equipped item's sampled variable scope. */
        public BedrockAttachableBindings.Resolved bindings(final BedrockAttachableBindings bindings) throws IOException {
            return bindings.evaluate(this.molang);
        }

        /** Evaluates draw-time scale after the sampled graph, without rerunning animation scripts. */
        public BedrockBoneAnimation.Vector scale() {
            return BedrockActorAnimation.this.scale.sample(this.molang);
        }

        public SoundCue soundCue(final BedrockAnimationSound sound) {
            final String event = soundAliases.get(sound.effect());
            return event == null || event.isEmpty() ? null : new SoundCue(event, sound.locator());
        }

        private List<Active> create(final List<Reference> references) {
            final List<Active> values = new ArrayList<>();
            for (final Reference reference : references) {
                final String name = reference.direct ? reference.name : aliases.get(reference.name);
                if (name == null || name.isEmpty()) continue;
                if (++this.allocated > 4096) break;
                values.add(
                        new Active(
                                reference,
                                name.startsWith("controller.animation.") || controllers.containsKey(name),
                                animations.get(name),
                                controllers.get(name)));
            }
            return List.copyOf(values);
        }

        private void run(final List<BedrockMolang.Program> programs) {
            programs.forEach(program -> this.molang.evaluate(program, 0));
        }

        private final class Active {
            private final Reference reference;
            private final boolean controllerReference;
            private final BedrockBoneAnimation animation;
            private final Controller controller;
            private final Map<String, StatePlayback> states = new HashMap<>();
            private BedrockBoneAnimation.Playback playback;
            private StatePlayback current, outgoing, pending;
            private float elapsed, blendTime;

            private Active(
                    final Reference reference,
                    final boolean controllerReference,
                    final BedrockBoneAnimation animation,
                    final Controller controller) {
                this.reference = reference;
                this.controllerReference = controllerReference;
                this.animation = animation;
                this.controller = controller;
                if (animation != null) this.playback = animation.playback(molang);
            }

            private boolean completed() {
                return this.playback != null
                        ? this.playback.completed()
                        : this.current != null && this.current.completed;
            }

            private void reset() {
                this.elapsed = 0;
                if (this.animation != null) this.playback = this.animation.playback(molang);
                // Native nested controllers retain their selected state when their player resets.
                else if (this.current != null) this.current.reset();
            }

            private StatePlayback state(final String name) {
                return this.states.computeIfAbsent(
                        name, key -> new StatePlayback(this.controller.states.getOrDefault(key, EMPTY_STATE)));
            }

            private void apply(
                    final float time,
                    final float inheritedWeight,
                    final Map<String, ?> queries,
                    final Map<String, BedrockBoneAnimation.Transform> pose) {
                // Unresolved native animation players retain their incomplete state without
                // updates.
                if (this.playback == null && !this.controllerReference) return;
                final float weight = inheritedWeight * molang.evaluate(this.reference.weight, 1);
                if (weight < Math.ulp(1F)) return;
                if (this.playback != null) {
                    this.elapsed += delta;
                    this.animation.compose(
                            pose, this.playback.sample(this.elapsed, queries, pose, eventsEnabled, Playback.this::sound, Playback.this::particle), weight);
                    molang.queries(queries, 0, time, delta);
                    return;
                }
                if (this.controller == null) return;
                final Map<String, BedrockBoneAnimation.Transform> previousPose =
                        weight == 1F ? null : new LinkedHashMap<>(pose);
                final var saved = molang.saveVariables(this.controller.variables);
                StatePlayback entered = null;
                try {
                    final boolean first = this.current == null;
                    if (first) this.current = this.state(this.controller.initial);
                    if (this.pending != null) {
                        final StatePlayback previous = this.current;
                        if (!first) {
                            queryState = previous;
                            previous.time += delta;
                        }
                        this.current = this.pending;
                        this.pending = null;
                        this.current.reset();
                        this.outgoing = first || previous.definition.blend.isEmpty() ? null : previous;
                        this.blendTime = 0;
                        if (!first && previous != this.current && eventsEnabled)
                            run(previous.definition.exit);
                        if (first || previous != this.current) {
                            if (eventsEnabled) run(this.current.definition.entry);
                            entered = this.current;
                        }
                    } else if (first && this.controller.deferredEntry) {
                        this.current.reset();
                        if (eventsEnabled) run(this.current.definition.entry);
                        entered = this.current;
                    } else {
                        queryState = this.current;
                        this.current.time += delta;
                        boolean transitioned = false;
                        for (final Transition transition : this.current.definition.transitions) {
                            if (molang.evaluate(transition.condition, 0) == 0) continue;
                            final StatePlayback previous = this.current;
                            this.current = this.state(transition.target);
                            this.current.reset();
                            this.outgoing = previous.definition.blend.isEmpty() ? null : previous;
                            this.blendTime = 0;
                            if (!first && previous != this.current && eventsEnabled)
                                run(previous.definition.exit);
                            if (first || previous != this.current) {
                                if (eventsEnabled) run(this.current.definition.entry);
                                entered = this.current;
                            }
                            transitioned = true;
                            break;
                        }
                        if (first && !transitioned) {
                            if (eventsEnabled) run(this.current.definition.entry);
                            entered = this.current;
                        }
                    }
                    this.applyStates(time, weight, queries, pose);
                    if (previousPose != null) BedrockBoneAnimation.weightController(pose, previousPose, weight);
                    // The native controller queues entry sounds after its sampled children.
                    if (entered != null && eventsEnabled) {
                        entered.definition.particles.forEach(declaration -> Playback.this.particle(
                                new BedrockAnimationParticle.Cue(declaration, molang.copy())));
                        entered.definition.sounds.forEach(Playback.this::sound);
                    }
                } finally {
                    queryState = null;
                    molang.restoreVariables(saved);
                }
            }

            private void applyStates(
                    final float time, final float weight, final Map<String, ?> queries,
                    final Map<String, BedrockBoneAnimation.Transform> pose) {
                if (this.outgoing == null) {
                    this.current.apply(time, weight, queries, pose);
                    return;
                }
                this.outgoing.time += delta;
                this.blendTime += delta;
                final float oldWeight = curve(this.outgoing.definition.blend, this.blendTime);
                if (oldWeight < Math.ulp(1F)) {
                    final StatePlayback previous = this.outgoing;
                    this.outgoing = null;
                    this.blendTime = 0;
                    this.current.apply(time, weight, queries, pose);
                    previous.time = 0;
                } else if (this.outgoing.definition.shortestPath) {
                    final Map<String, BedrockBoneAnimation.Transform>
                            before = new LinkedHashMap<>(),
                            after = new LinkedHashMap<>();
                    this.outgoing.apply(time, 1, queries, before);
                    this.current.apply(time, 1, queries, after);
                    BedrockBoneAnimation.blendStates(pose, before, after, 1 - oldWeight);
                } else {
                    // The target controller uses curve weights directly during a crossfade.
                    this.outgoing.apply(time, oldWeight, queries, pose);
                    this.current.apply(time, 1 - oldWeight, queries, pose);
                }
            }
        }

        private final class StatePlayback {
            private State definition;
            private final List<Active> children;
            private long commandRevision;
            private float time;
            private boolean completed;

            private StatePlayback(final State definition) {
                this.definition = definition;
                this.children = new ArrayList<>(create(definition.animations));
            }

            private void bind(final Reference reference) {
                if (this.children.stream().noneMatch(child -> child.reference.name.equals(reference.name)))
                    this.children.addAll(create(List.of(reference)));
            }

            private void command(final NativeAnimationControllers.State command) throws IOException {
                if (this.commandRevision == command.selection()) return;
                final List<Transition> transitions = new ArrayList<>(this.definition.transitions);
                for (final var transition : command.transitions()) {
                    if (transitions.stream().noneMatch(existing -> existing.target.equals(transition.target())
                            && existing.source.equals(transition.expression()))) {
                        BedrockMolang.Program condition;
                        try {
                            condition = BedrockMolang.Program.parse(
                                    new JsonPrimitive(transition.expression()), 0);
                        } catch (IOException invalid) {
                            Logger.getLogger(BedrockActorAnimation.class.getName()).log(
                                    Level.WARNING, "Invalid server actor stop expression", invalid);
                            condition = BedrockMolang.Program.parse(null, 0);
                        }
                        transitions.add(new Transition(transition.target(), condition, transition.expression()));
                    }
                }
                this.definition = new State(this.definition.animations, List.copyOf(transitions),
                        this.definition.entry, this.definition.exit, this.definition.sounds, this.definition.particles,
                        this.definition.variables, command.blendOutTime() == 0 ? List.of()
                                : List.of(new Point(0, 1), new Point(command.blendOutTime(), 0)), true);
                this.commandRevision = command.selection();
            }

            private boolean allFinished() {
                return this.children.stream().allMatch(Active::completed);
            }

            private boolean anyFinished() {
                return this.children.stream().anyMatch(Active::completed);
            }

            private void reset() {
                this.time = 0;
                this.completed = false;
                this.children.forEach(Active::reset);
            }

            private void apply(
                    final float time,
                    final float weight,
                    final Map<String, ?> queries,
                    final Map<String, BedrockBoneAnimation.Transform> pose) {
                if (weight < Math.ulp(1F)) return;
                for (final var variable : this.definition.variables.entrySet())
                    molang.variable(variable.getKey(), variable.getValue().sample(molang));
                for (final Active child : this.children) child.apply(time, weight, queries, pose);
                this.completed = this.allFinished();
            }
        }
    }

    private record Reference(String name, BedrockMolang.Program weight, boolean direct) {
        private Reference(final String name, final BedrockMolang.Program weight) {
            this(name, weight, false);
        }
    }

    private record Transition(String target, BedrockMolang.Program condition, String source) {}

    private record Point(float input, float output) {}

    private record Variable(BedrockMolang.Program input, List<Point> curve) {
        float sample(final BedrockMolang molang) {
            final float value = molang.evaluate(this.input, 0);
            return this.curve.isEmpty() ? value : BedrockActorAnimation.curve(this.curve, value);
        }
    }

    private static float curve(final List<Point> points, final float value) {
        if (value <= points.getFirst().input) return points.getFirst().output;
        for (int index = 1; index < points.size(); index++) {
            final Point right = points.get(index), left = points.get(index - 1);
            if (value <= right.input)
                return left.output
                        + (right.output - left.output)
                                * (value - left.input)
                                / (right.input - left.input);
        }
        return points.getLast().output;
    }

    private record State(
            List<Reference> animations,
            List<Transition> transitions,
            List<BedrockMolang.Program> entry,
            List<BedrockMolang.Program> exit,
            List<BedrockAnimationSound> sounds,
            List<BedrockAnimationParticle> particles,
            Map<String, Variable> variables,
            List<Point> blend,
            boolean shortestPath) {}

    private static final State EMPTY_STATE = new State(List.of(), List.of(), List.of(), List.of(),
            List.of(), List.of(), Map.of(), List.of(), false);

    private record ControllerResource(JsonObject definition, boolean deferredEntry) {}

    /*
     * Parsed animations and controllers are immutable, so every actor that resolves the same pack definition shares
     * one parse. Each player appearance used to parse the full player graph again, which kept millions of Molang
     * programs alive in a busy lobby. Keys are weak and compared by identity, so a replaced pack releases its parses.
     */
    private static final Map<JsonObject, BedrockBoneAnimation> ANIMATIONS = new MapMaker().weakKeys().makeMap();
    private static final Map<JsonObject, Controller> CONTROLLERS = new MapMaker().weakKeys().makeMap();
    private static final Map<JsonObject, Controller> DEFERRED_CONTROLLERS = new MapMaker().weakKeys().makeMap();

    private interface Parser<T> {
        T parse(JsonObject definition) throws IOException;
    }

    private static <T> T parsed(final Map<JsonObject, T> cache, final JsonObject definition, final Parser<T> parser) throws IOException {
        final T cached = cache.get(definition);
        if (cached != null) return cached;
        final T parsed = parser.parse(definition);
        cache.put(definition, parsed);
        return parsed;
    }

    private record Controller(
            String initial,
            Map<String, State> states,
            Set<String> variables,
            boolean deferredEntry) {
        static Controller read(final JsonObject definition, final boolean deferredEntry)
                throws IOException {
            final Map<String, State> states = new LinkedHashMap<>();
            final JsonObject source = definition.getAsJsonObject("states");
            if (source == null || source.isEmpty() || source.size() > 128)
                throw new IOException("Invalid actor controller state count");
            for (final var entry : source.entrySet()) {
                final JsonObject state = entry.getValue().getAsJsonObject();
                final List<Transition> transitions = new ArrayList<>();
                if (state.has("transitions"))
                    for (final JsonElement transition : state.getAsJsonArray("transitions")) {
                        if (transition.getAsJsonObject().size() != 1)
                            throw new IOException("Invalid actor controller transition");
                        final var target =
                                transition.getAsJsonObject().entrySet().iterator().next();
                        if (!source.has(target.getKey()))
                            throw new IOException(
                                    "The actor controller transition target is missing");
                        transitions.add(
                                new Transition(
                                        target.getKey(),
                                        BedrockMolang.Program.parse(target.getValue(), 0), target.getValue().getAsString()));
                    }
                final Map<String, Variable> variables = new LinkedHashMap<>();
                if (state.has("variables"))
                    for (final var variable : state.getAsJsonObject("variables").entrySet()) {
                        final JsonObject data = variable.getValue().getAsJsonObject();
                        final List<Point> curve = new ArrayList<>();
                        if (data.has("remap_curve"))
                            for (final var point : data.getAsJsonObject("remap_curve").entrySet()) {
                                final float input = Float.parseFloat(point.getKey()),
                                        output = point.getValue().getAsFloat();
                                if (!Float.isFinite(input) || !Float.isFinite(output))
                                    throw new IOException("Invalid actor variable curve");
                                curve.add(new Point(input, output));
                            }
                        curve.sort(Comparator.comparingDouble(Point::input));
                        for (int index = 1; index < curve.size(); index++)
                            if (curve.get(index).input == curve.get(index - 1).input)
                                throw new IOException("Duplicate actor variable curve point");
                        variables.put(
                                variable.getKey(),
                                new Variable(
                                        BedrockMolang.Program.parse(data.get("input"), 0),
                                        List.copyOf(curve)));
                    }
                states.put(
                        entry.getKey(),
                        new State(
                                references(state.get("animations")),
                                List.copyOf(transitions),
                                programs(state.get("on_entry")),
                                programs(state.get("on_exit")),
                                BedrockAnimationSound.entries(state.get("sound_effects")),
                                BedrockAnimationParticle.entries(state.get("particle_effects")),
                                Collections.unmodifiableMap(variables),
                                blend(state.get("blend_transition")),
                                state.has("blend_via_shortest_path")
                                        && state.get("blend_via_shortest_path").getAsBoolean()));
            }
            final String declared =
                    definition.has("initial_state")
                            ? definition.get("initial_state").getAsString()
                            : "default";
            if (states.isEmpty())
                throw new IOException("The actor controller has no states");
            // Native falls back to state 0, the alphabetically first state name, when the initial state does not
            // exist: Dedicated Server 1.26.66.1 logs "state absent not found - defaulting to using state 0".
            // The Hive's Murder Mystery bux_store controller declares neither initial_state nor a default state.
            final String initial = states.containsKey(declared) ? declared : new TreeMap<>(states).firstKey();
            final Set<String> variables = new HashSet<>();
            states.values().forEach(state -> variables.addAll(state.variables.keySet()));
            return new Controller(
                    initial, Map.copyOf(states), Set.copyOf(variables), deferredEntry);
        }
    }

    private static boolean deferredEntry(final String version) throws IOException {
        final String[] parts = version.split("\\.", -1);
        if (parts.length != 3) throw new IOException("Invalid actor controller format version");
        final int[] threshold = {1, 18, 10};
        int comparison = 0;
        for (int index = 0; index < parts.length; index++) {
            final int value;
            try {
                if (!parts[index].matches("[0-9]{1,5}")) throw new NumberFormatException();
                value = Integer.parseInt(parts[index]);
                if (value > 65535) throw new NumberFormatException();
            } catch (NumberFormatException e) {
                throw new IOException("Invalid actor controller format version", e);
            }
            if (comparison == 0) comparison = Integer.compare(value, threshold[index]);
        }
        return comparison >= 0;
    }

    private static List<Point> blend(final JsonElement definition) throws IOException {
        if (definition == null) return List.of();
        if (!definition.isJsonPrimitive() || !definition.getAsJsonPrimitive().isNumber())
            throw new IOException("Invalid actor transition blend");
        final float duration = definition.getAsFloat();
        if (!Float.isFinite(duration) || duration < 0 || duration > 600)
            throw new IOException("Invalid actor transition duration");
        return duration == 0 ? List.of() : List.of(new Point(0, 1), new Point(duration, 0));
    }

    private static Map<String, String> checkedAliases(final Map<String, String> aliases, final String kind)
            throws IOException {
        if (aliases.size() > 4096) throw new IOException("Too many actor " + kind + " aliases");
        for (final var entry : aliases.entrySet()) {
            if (entry.getKey().length() > 512 || entry.getValue().length() > 512)
                throw new IOException("Invalid actor " + kind + " alias");
        }
        return aliases;
    }

    private static List<BedrockMolang.Program> scriptLines(final List<String> lines) throws IOException {
        return lines.isEmpty() ? List.of() : List.of(BedrockMolang.Program.script(lines));
    }

    private static List<Reference> references(final JsonElement definitions) throws IOException {
        if (definitions == null) return List.of();
        final List<Reference> result = new ArrayList<>();
        for (final JsonElement element : definitions.getAsJsonArray()) {
            if (element.isJsonPrimitive() && element.getAsJsonPrimitive().isString())
                result.add(
                        new Reference(element.getAsString(), BedrockMolang.Program.parse(null, 1)));
            else {
                if (element.getAsJsonObject().isEmpty())
                    throw new IOException("Invalid actor animation reference");
                for (final var entry : element.getAsJsonObject().entrySet()) {
                    result.add(
                            new Reference(
                                    entry.getKey(), BedrockMolang.Program.parse(entry.getValue(), 1)));
                }
            }
        }
        if (result.size() > 256) throw new IOException("Too many actor animation references");
        return List.copyOf(result);
    }

    private static List<BedrockMolang.Program> programs(final JsonElement definitions)
            throws IOException {
        return definitions == null ? List.of() : List.of(BedrockMolang.Program.script(definitions));
    }

}
