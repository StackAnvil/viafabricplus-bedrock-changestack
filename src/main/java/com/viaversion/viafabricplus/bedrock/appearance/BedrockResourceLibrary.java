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

import com.viaversion.viafabricplus.bedrock.json.GsonTrees;
import com.viaversion.viafabricplus.bedrock.render.BedrockActorMaterialDefinitions;
import com.google.common.base.Ascii;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;
import net.raphimc.viabedrock.api.resourcepack.BaseGameVersion;
import net.raphimc.viabedrock.api.resourcepack.NativeActorLibrary;
import net.raphimc.viabedrock.api.resourcepack.ResourcePack;
import net.raphimc.viabedrock.api.resourcepack.SoundTranslations;
import net.raphimc.viabedrock.api.resourcepack.content.InMemoryContent;
import net.raphimc.viabedrock.api.resourcepack.definition.EntityDefinitions;
import net.raphimc.viabedrock.protocol.data.ProtocolConstants;
import java.awt.image.BufferedImage;
import net.raphimc.viabedrock.protocol.storage.ResourcePackStorage;
import java.io.IOException;
import java.lang.ref.SoftReference;
import java.nio.charset.StandardCharsets;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.IntUnaryOperator;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.random.RandomGenerator;
import java.util.regex.Pattern;
import java.util.stream.Stream;

/** Vanilla resources in pack order, with identifier overrides and per-resource format versions. */
final class BedrockResourceLibrary {
    /** Actor references inherit the verified native library before accepted pack overrides. */
    static BedrockResourceLibrary serverActors(final BedrockResourceLibrary builtin,
            final ResourcePackStorage stack) throws IOException {
        return withServerPacks(builtin == null ? null : builtin.forVersion(stack.getBaseGameVersion()), NativeActorLibrary
                .resources(stack.getPackStackBottomToTop(), stack::isServerPack).stream()
                .map(NativeActorLibrary.Layer::resources).toList());
    }

    private static final int MAX_VERSION_VIEWS = 4;
    private static final Pattern VERSION_PACK =
            Pattern.compile("vanilla_(0|[1-9][0-9]*)\\.(0|[1-9][0-9]*)(?:\\.(0|[1-9][0-9]*))?");
    private static final Pattern MODEL_IDENTIFIER =
            Pattern.compile("(?:[a-z0-9_.-]{1,64}:)?geometry\\.[a-zA-Z0-9_.'-]{1,128}");
    private final BaseGameVersion baseGameVersion;
    private final BedrockResourceLibrary vanillaSource;
    private final Map<BaseGameVersion, BedrockResourceLibrary> versions = new LinkedHashMap<>(MAX_VERSION_VIEWS, .75F, true);
    private final List<Pack> packs;
    private final BedrockResourceLibrary inherited;
    private final Map<DefinitionKey, Map<String, Definition>> definitions = new HashMap<>();
    private Map<String, List<EntityLayer>> entitySources;
    private int[] entityVersion;
    private final Map<String, JsonObject> entities = new ConcurrentHashMap<>();
    private final Map<byte[], JsonObject> documents = new IdentityHashMap<>();
    private List<ResourcePack> resourcePacks;
    private List<NativeActorLibrary.Layer> actorLayers;
    // Model identifiers index their source bytes, and only models an actor reads stay parsed. Keeping every parsed
    // geometry held about 300 MB per library on Mineville, whose packs ship 48 MB of model JSON.
    private final Map<String, List<ModelSource>> models;
    private final Map<String, JsonObject> parsedModels = new ConcurrentHashMap<>();
    private final SoundCatalog sounds;
    private final SoundTranslations translations;
    private final Map<String, BedrockLevelSounds.Configured> levelSounds;
    private BedrockActorMaterialDefinitions materials;

    // Actors share the indexes for this exact pack stack and base version, but keep their own playback state.
    private BedrockActorAnimation.ServerResources animationResources;
    private BedrockActorAnimation.RenderControllers renderControllers;

    synchronized BedrockActorAnimation.ServerResources animationResources() throws IOException {
        if (this.animationResources == null) this.animationResources = BedrockActorAnimation.loadAnimations(this);
        return this.animationResources;
    }

    synchronized BedrockActorAnimation.RenderControllers renderControllers() throws IOException {
        if (this.renderControllers == null) this.renderControllers = BedrockActorAnimation.RenderControllers.load(this);
        return this.renderControllers;
    }

    private BedrockResourceLibrary(final List<Pack> packs) throws IOException {
        this(packs, null);
    }

    private BedrockResourceLibrary(final List<Pack> packs, final BedrockResourceLibrary builtin) throws IOException {
        this(packs, builtin, builtin == null ? BaseGameVersion.CURRENT : builtin.baseGameVersion,
                builtin == null ? null : builtin.vanillaSource);
    }

    private BedrockResourceLibrary(final List<Pack> packs, final BedrockResourceLibrary builtin,
                                  final BaseGameVersion version, final BedrockResourceLibrary source) throws IOException {
        this.baseGameVersion = version;
        this.vanillaSource = source == null ? this : source;
        this.packs = List.copyOf(packs);
        this.inherited = builtin;
        final Map<String, List<ModelSource>> models = new LinkedHashMap<>();
        if (builtin != null) models.putAll(builtin.models);
        for (int index = builtin == null ? 0 : builtin.packs.size(); index < packs.size(); index++) {
            final Pack pack = packs.get(index);
            final Map<String, List<ModelSource>> local = new LinkedHashMap<>();
            for (final var entry : pack.files.entrySet()) {
                if (!entry.getKey().startsWith("models/") || !entry.getKey().endsWith(".json"))
                    continue;
                final JsonObject document = json(entry.getValue());
                if (document.has("minecraft:geometry")) {
                    final JsonArray elements = document.getAsJsonArray("minecraft:geometry");
                    for (int element = 0; element < elements.size(); element++) {
                        final String identifier =
                                elements.get(element).getAsJsonObject()
                                        .getAsJsonObject("description")
                                        .get("identifier")
                                        .getAsString();
                        final ModelSource model = new ModelSource(entry.getValue(), null, element);
                        addModel(local, identifier, model, model.select(document));
                    }
                } else {
                    for (final var definition : document.entrySet()) {
                        if (!definition.getKey().startsWith("geometry.")) continue;
                        final ModelSource model = new ModelSource(entry.getValue(), definition.getKey(), -1);
                        addModel(local, definition.getKey().split(":", -1)[0], model, model.select(document));
                    }
                }
            }
            // Identifier overrides replace the entire lower-pack definition, except that Windows 1.26.60.5 keeps a
            // legacy (1.8.0) definition over a higher "minecraft:geometry" one. The vanilla_1.21.90 villager_v2 copy
            // omits the brim's bind_pose_rotation, and native farmers keep the base pack's flat brim.
            local.forEach((identifier, documents) -> {
                final List<ModelSource> lower = models.get(identifier);
                if (lower != null && lower.stream().noneMatch(ModelSource::geometryArray)
                        && documents.stream().allMatch(ModelSource::geometryArray)) return;
                models.put(identifier, documents);
            });
        }
        models.replaceAll((name, documents) -> List.copyOf(documents));
        this.models = Map.copyOf(models);
        final List<Pack> added = packs.subList(builtin == null ? 0 : builtin.packs.size(), packs.size());
        this.sounds = this.readSounds(added);
        final var languagePacks = added.stream().map(Pack::files).toList();
        this.translations = builtin == null
                ? new SoundTranslations(languagePacks)
                : builtin.translations.withOverrides(languagePacks);
        final Map<String, BedrockLevelSounds.Configured> levelSounds = new LinkedHashMap<>();
        if (builtin != null) levelSounds.putAll(builtin.levelSounds);
        for (final Pack pack : added) {
            final byte[] bytes = pack.files.get("sounds.json");
            if (bytes != null) levelSounds.putAll(BedrockLevelSounds.read(json(bytes)));
            if (levelSounds.size() > 4096) throw new IOException("Too many configured level sounds");
        }
        this.levelSounds = Map.copyOf(levelSounds);
    }

    static BedrockResourceLibrary read(final Map<String, byte[]> files) throws IOException {
        try {
            final Map<String, Map<String, byte[]>> grouped = new LinkedHashMap<>();
            for (final var entry : files.entrySet()) {
                if (!entry.getKey().startsWith("library/")) continue;
                BedrockBuiltinAssets.validPath(entry.getKey());
                final String path = entry.getKey().substring("library/".length());
                final int separator = path.indexOf('/');
                if (separator < 0 || !packName(path.substring(0, separator)))
                    throw new IOException("Invalid vanilla resource pack");
                grouped.computeIfAbsent(path.substring(0, separator), name -> new LinkedHashMap<>())
                        .put(path.substring(separator + 1), entry.getValue());
            }
            final List<Pack> packs = new ArrayList<>();
            for (final String name : grouped.keySet().stream().sorted(PACK_ORDER).toList()) {
                if (!packs.isEmpty() && PACK_ORDER.compare(packs.getLast().name, name) == 0)
                    throw new IOException("Ambiguous vanilla overlay version");
                packs.add(new Pack(name, Collections.unmodifiableMap(grouped.get(name))));
            }
            return new BedrockResourceLibrary(packs);
        } catch (RuntimeException invalid) {
            throw new IOException("Invalid vanilla resource library", invalid);
        }
    }

    BaseGameVersion baseGameVersion() {
        return this.baseGameVersion;
    }

    static BedrockResourceLibrary empty(final BaseGameVersion version) throws IOException {
        return new BedrockResourceLibrary(List.of(), null, version, null);
    }

    /** Select before merging server packs, whose resources remain independent of the vanilla cutoff. */
    synchronized BedrockResourceLibrary forVersion(final BaseGameVersion version) throws IOException {
        if (this.inherited != null) {
            throw new IllegalStateException("Select vanilla resources before server overrides");
        }
        if (this.vanillaSource != this) {
            return this.vanillaSource.forVersion(version);
        }
        if (this.baseGameVersion.equals(version)) {
            return this;
        }
        final var cached = this.versions.get(version);
        if (cached != null) {
            return cached;
        }
        final var selected = new BedrockResourceLibrary(this.packs.stream()
                .filter(pack -> BaseGameVersion.vanillaLayer(pack.name).compareTo(version) <= 0).toList(), null, version, this);
        if (this.versions.size() == MAX_VERSION_VIEWS) {
            this.versions.remove(this.versions.keySet().iterator().next());
        }
        this.versions.put(version, selected);
        return selected;
    }

    static BedrockResourceLibrary withServerPacks(final BedrockResourceLibrary builtin, final List<Map<String, byte[]>> serverPacks) throws IOException {
        final List<Pack> packs = new ArrayList<>();
        if (builtin != null) packs.addAll(builtin.packs);
        for (int index = 0; index < serverPacks.size(); index++) packs.add(new Pack(Integer.toString(index), serverPacks.get(index)));
        return new BedrockResourceLibrary(packs, builtin);
    }

    static boolean packName(final String name) {
        if (name.equals("vanilla") || name.equals("vanilla_base")) return true;
        final var match = VERSION_PACK.matcher(name);
        if (!match.matches()) return false;
        try {
            for (int part = 1; part <= 3; part++)
                if (match.group(part) != null) Integer.parseInt(match.group(part));
            return true;
        } catch (NumberFormatException invalid) {
            return false;
        }
    }

    private static final Comparator<String> PACK_ORDER =
            (left, right) -> {
                final int leftRank = rank(left), rightRank = rank(right);
                if (leftRank != rightRank) return Integer.compare(leftRank, rightRank);
                if (leftRank < 2) return 0;
                final String[] leftParts = left.substring("vanilla_".length()).split("\\.");
                final String[] rightParts = right.substring("vanilla_".length()).split("\\.");
                for (int part = 0; part < 3; part++) {
                    final int result =
                            Integer.compare(
                                    part < leftParts.length ? Integer.parseInt(leftParts[part]) : 0,
                                    part < rightParts.length
                                            ? Integer.parseInt(rightParts[part])
                                            : 0);
                    if (result != 0) return result;
                }
                return 0;
            };

    private static int rank(final String pack) {
        return pack.equals("vanilla") ? 0 : pack.equals("vanilla_base") ? 1 : 2;
    }

    List<String> packNames() {
        return this.packs.stream().map(Pack::name).toList();
    }

    /** Native visual and actor dependencies in pack order, below core metadata and server overrides. */
    synchronized List<ResourcePack> resourcePacks() {
        if (this.resourcePacks != null) return this.resourcePacks;
        final List<ResourcePack> result = new ArrayList<>();
        for (final Pack pack : this.packs) {
            final var content = new InMemoryContent();
            for (final var entry : pack.files.entrySet()) {
                final String path = entry.getKey();
                if (path.equals("textures/item_texture.json") || path.equals("textures/terrain_texture.json")
                        || path.startsWith("materials/") && path.endsWith(".material")
                        || path.endsWith(".json") && List.of("attachables/", "models/", "animations/",
                            "animation_controllers/", "render_controllers/").stream().anyMatch(path::startsWith)
                        || path.startsWith("ui/") && path.endsWith(".json")
                        || path.startsWith("font/") && (path.endsWith(".ttf") || path.endsWith(".png") || path.endsWith(".json"))
                        || path.startsWith("textures/")
                        && (path.endsWith(".png") || path.endsWith(".jpg") || path.endsWith(".tga")
                            || path.endsWith(".json") && Stream.of("png", "jpg", "tga")
                                .anyMatch(extension -> pack.files.containsKey(path.substring(0, path.length() - 4) + extension))))
                    content.put(path, entry.getValue());
            }
            if (content.size() == 0) continue;
            final JsonObject manifest = new JsonObject(), header = new JsonObject();
            manifest.addProperty("format_version", 2);
            header.addProperty("name", "Licensed Bedrock resources: " + pack.name);
            header.addProperty("uuid", UUID.nameUUIDFromBytes(
                    ("viafabricplus-bedrock/builtin-images/" + pack.name).getBytes(StandardCharsets.UTF_8)).toString());
            final JsonArray version = new JsonArray();
            version.add(1);
            version.add(0);
            version.add(0);
            header.add("version", version);
            if (packName(pack.name)) {
                final var cutoff = BaseGameVersion.vanillaLayer(pack.name);
                final var minimum = new JsonArray();
                minimum.add(cutoff.major());
                minimum.add(cutoff.minor());
                minimum.add(cutoff.patch());
                header.add("min_engine_version", minimum);
            }
            manifest.add("header", header);
            content.putString("manifest.json", manifest.toString());
            result.add(new ResourcePack(content));
        }
        this.resourcePacks = List.copyOf(result);
        return this.resourcePacks;
    }

    /** Select the immutable bundled actor payload once, sharing bytes with the licensed library. */
    synchronized List<NativeActorLibrary.Layer> actorLayers() throws IOException {
        if (this.actorLayers == null) this.actorLayers = NativeActorLibrary
                .resources(this.resourcePacks(), _ -> false);
        return this.actorLayers;
    }

    byte[] file(final String path) throws IOException {
        BedrockBuiltinAssets.validPath(path);
        for (int index = this.packs.size() - 1; index >= 0; index--) {
            final byte[] bytes = this.packs.get(index).files.get(path);
            if (bytes != null) return bytes;
        }
        return null;
    }

    /** Resolve a short texture name within the highest matching pack before considering its format. */
    BufferedImage image(final String path) throws IOException {
        BedrockBuiltinAssets.validPath(path);
        for (int index = this.packs.size() - 1; index >= 0; index--) {
            final var content = new InMemoryContent();
            final var files = this.packs.get(index).files;
            if (files.containsKey(path)) content.put(path, files.get(path));
            for (final String extension : List.of(".png", ".jpg", ".tga")) {
                final byte[] bytes = files.get(path + extension);
                if (bytes != null) content.put(path + extension, bytes);
            }
            if (content.size() == 0) continue;
            final var resource = content.getShortnameImage(path);
            if (resource == null) throw new IOException("Invalid native actor texture " + path);
            final var image = resource.getImage();
            if (image == null || image.getWidth() < 1 || image.getHeight() < 1
                    || image.getWidth() > 4096 || image.getHeight() > 4096)
                throw new IOException("Invalid native actor texture dimensions " + path);
            return image;
        }
        throw new IOException("Missing native actor texture " + path);
    }

    BedrockActorMaterialDefinitions materials() throws IOException {
        if (this.materials != null) return this.materials;
        final List<com.viaversion.viaversion.libs.gson.JsonObject> documents = new ArrayList<>();
        for (final Pack pack : this.packs) {
            for (final var entry : pack.files.entrySet()) {
                if (!entry.getKey().startsWith("materials/") || !entry.getKey().endsWith(".material")) continue;
                final var document = com.viaversion.viaversion.libs.gson.JsonParser.parseString(
                    new String(entry.getValue(), StandardCharsets.UTF_8)).getAsJsonObject();
                documents.add(packName(pack.name) ? BedrockActorMaterialDefinitions.nativeDefinitions(document) : document);
            }
        }
        this.materials = BedrockActorMaterialDefinitions.read(documents);
        return this.materials;
    }

    JsonObject particle(final String identifier) throws IOException {
        JsonObject selected = null;
        int count = 0;
        for (final Pack pack : this.packs) {
            final Map<String, JsonObject> local = new LinkedHashMap<>();
            for (final var entry : pack.files.entrySet()) {
                if (!entry.getKey().startsWith("particles/") || !entry.getKey().endsWith(".json")) continue;
                if (++count > 4096) throw new IOException("Too many particle definitions");
                final JsonObject document = BedrockParticleDefinition.read(entry.getValue());
                final String name = document.getAsJsonObject("particle_effect").getAsJsonObject("description").get("identifier").getAsString();
                final JsonObject previous = local.putIfAbsent(name, document);
                if (previous != null && !previous.equals(document)) throw new IOException("Conflicting particle identifiers");
            }
            if (local.containsKey(identifier)) selected = local.get(identifier);
        }
        return selected;
    }

    byte[] particleTexture(final String path) throws IOException {
        BedrockBuiltinAssets.validPath(path);
        for (int index = this.packs.size() - 1; index >= 0; index--) {
            final Map<String, byte[]> files = this.packs.get(index).files;
            if (path.endsWith(".png") || path.endsWith(".tga")) {
                if (files.containsKey(path)) return files.get(path);
            } else {
                for (final String extension : List.of(".png", ".tga"))
                    if (files.containsKey(path + extension)) return files.get(path + extension);
            }
        }
        return null;
    }

    byte[] sound(final String path) throws IOException {
        BedrockBuiltinAssets.validPath(path);
        if (!path.startsWith("sounds/")) throw new IOException("Invalid built-in sound path");
        if (path.endsWith(".fsb") || path.endsWith(".ogg") || path.endsWith(".wav")) return this.file(path);
        // Search the highest pack first, then the native FSB, OGG, WAV format order.
        for (int index = this.packs.size() - 1; index >= 0; index--) {
            final Map<String, byte[]> files = this.packs.get(index).files;
            for (final String extension : List.of(".fsb", ".ogg", ".wav")) {
                final byte[] bytes = files.get(path + extension);
                if (bytes != null) return bytes;
            }
        }
        return null;
    }

    BedrockSoundEvent soundDefinition(final String event) { return this.sounds.events().get(event); }

    String translate(final String key, final String locale) { return this.translations.translate(key, locale); }

    BedrockBuiltinAssets.Contents.ResolvedSound soundEvent(
            final String name, final IntUnaryOperator random,
            final float volume, final float pitch, final boolean forceNonpositional) throws IOException {
        final BedrockSoundEvent event = this.sounds.events().get(name);
        if (event == null) return null;
        final BedrockSoundEvent.Selection selection = event.select(random, volume, pitch, forceNonpositional);
        if (selection == null) return null;
        return new BedrockBuiltinAssets.Contents.ResolvedSound(
                event, selection, BedrockSoundFile.read(this.sound(selection.sample().name())));
    }

    LevelSound levelSound(
            final String name, final RandomGenerator random) {
        final String canonical = BedrockLevelSounds.name(name);
        if (canonical == null) return null;
        final BedrockLevelSounds.Configured configured = this.levelSounds.get(canonical);
        if (configured == null || configured.sound().isEmpty()) return null;
        final float pitch = configured.pitch().sample(random);
        final float volume = BedrockLevelSounds.volume(configured.volume().sample(random));
        if (volume <= 0) return null;
        return new LevelSound(configured.sound(), volume, pitch);
    }

    record LevelSound(String name, float volume, float pitch) {}

    JsonObject model(final String identifier) throws IOException {
        final List<ModelSource> definitions = this.models.get(identifier);
        if (definitions == null) return null;
        if (definitions.size() != 1) throw new IOException("The built-in model name is ambiguous");
        // An inherited model keeps one parsed copy in the library that indexed it. Sources compare their bytes by identity.
        if (this.inherited != null && definitions.equals(this.inherited.models.get(identifier))) return this.inherited.model(identifier);
        final JsonObject cached = this.parsedModels.get(identifier);
        if (cached != null) return cached;
        final JsonObject parsed = definitions.getFirst().select(parsedDocument(definitions.getFirst().bytes()));
        final JsonObject existing = this.parsedModels.putIfAbsent(identifier, parsed);
        return existing == null ? parsed : existing;
    }

    // Merged geometry files hold many models, so the latest few parsed files are kept while actors resolve theirs.
    // Soft references let a full heap drop them, since one merged file can parse to hundreds of megabytes.
    private static final int PARSED_MODEL_FILES = 4;
    private static final Map<byte[], SoftReference<JsonObject>> PARSED_FILES = new IdentityHashMap<>();
    private static final ArrayDeque<byte[]> PARSED_ORDER = new ArrayDeque<>();

    private static JsonObject parsedDocument(final byte[] bytes) throws IOException {
        synchronized (PARSED_FILES) {
            final var reference = PARSED_FILES.get(bytes);
            final JsonObject cached = reference == null ? null : reference.get();
            if (cached != null) return cached;
            final JsonObject document = json(bytes);
            if (reference == null) {
                if (PARSED_ORDER.size() == PARSED_MODEL_FILES) PARSED_FILES.remove(PARSED_ORDER.removeFirst());
                PARSED_ORDER.addLast(bytes);
            }
            PARSED_FILES.put(bytes, new SoftReference<>(document));
            return document;
        }
    }

    /** One geometry in a model file: an element of its "minecraft:geometry" array, or a legacy top-level key. */
    private record ModelSource(byte[] bytes, String key, int element) {
        boolean geometryArray() { return this.element >= 0; }

        JsonObject select(final JsonObject document) {
            final JsonObject selected = format(document);
            if (this.element >= 0) {
                final JsonArray geometries = new JsonArray();
                geometries.add(document.getAsJsonArray("minecraft:geometry").get(this.element).deepCopy());
                selected.add("minecraft:geometry", geometries);
            } else {
                selected.add(this.key, document.get(this.key).deepCopy());
            }
            return selected;
        }
    }

    /** Shares parsed native documents even after an independent actor view copies their byte buffers.
     * Accepted documents that differ remain local to that resource generation. */
    synchronized JsonObject document(final String path, final byte[] bytes) throws IOException {
        for (final Pack pack : this.packs) {
            final byte[] nativeBytes = pack.files.get(path);
            if (nativeBytes != null && Arrays.equals(nativeBytes, bytes)) {
                final var cached = this.documents.get(nativeBytes);
                if (cached != null) return cached;
                final var document = json(nativeBytes);
                this.documents.put(nativeBytes, document);
                return document;
            }
        }
        return json(bytes);
    }

    synchronized Map<String, Definition> definitions(final String directory, final String field)
            throws IOException {
        final var key = new DefinitionKey(directory, field);
        final var cached = this.definitions.get(key);
        if (cached != null) return cached;
        try {
            final Map<String, Definition> resolved = new LinkedHashMap<>();
            if (this.inherited != null) resolved.putAll(this.inherited.definitions(directory, field));
            for (int index = this.inherited == null ? 0 : this.inherited.packs.size(); index < this.packs.size(); index++) {
                final Pack pack = this.packs.get(index);
                final Map<String, Definition> local = new LinkedHashMap<>();
                for (final var entry : pack.files.entrySet()) {
                    if (!entry.getKey().startsWith(directory + "/")
                            || !entry.getKey().endsWith(".json")) continue;
                    final JsonObject document = this.document(entry.getKey(), entry.getValue());
                    final JsonObject definitions = document.getAsJsonObject(field);
                    if (definitions == null) continue;
                    final String version =
                            document.has("format_version")
                                    ? document.get("format_version").getAsString()
                                    : "1.10.0";
                    for (final var definition : definitions.entrySet()) {
                        final Definition value =
                                new Definition(definition.getValue().getAsJsonObject(), version);
                        final String name = field.equals("animations") ? Ascii.toLowerCase(definition.getKey()) : definition.getKey();
                        final Definition previous = local.put(name, value);
                        // Native animation registration replaces the complete definition on every load.
                        if (previous != null && !previous.equals(value) && !field.equals("animations"))
                            throw new IOException("Ambiguous resource identifier in " + pack.name);
                    }
                }
                resolved.putAll(local);
            }
            final var result = Map.copyOf(resolved);
            this.definitions.put(key, result);
            return result;
        } catch (RuntimeException invalid) {
            throw new IOException("Invalid actor animation resource", invalid);
        }
    }

    private synchronized int[] entityEngineVersion() throws IOException {
        if (this.entityVersion == null) this.entityVersion = this.readEntityEngineVersion();
        return this.entityVersion;
    }

    private int[] readEntityEngineVersion() throws IOException {
        final int[] target = engineVersion(new JsonPrimitive(ProtocolConstants.BEDROCK_VERSION_NAME));
        for (final Pack pack : this.packs.reversed()) {
            final byte[] manifest = pack.files.get("manifest.json");
            if (manifest == null) continue;
            final JsonObject header = json(manifest).getAsJsonObject("header");
            if (header == null || !header.has("min_engine_version")) continue;
            final int[] version = engineVersion(header.get("min_engine_version"));
            return Arrays.compare(version, target) <= 0 ? version : target;
        }
        return target;
    }

    private static int[] engineVersion(final JsonElement element) throws IOException {
        if (element == null) return new int[3];
        final String[] parts = element.isJsonArray()
                ? element.getAsJsonArray().asList().stream().map(JsonElement::getAsString).toArray(String[]::new)
                : element.getAsString().split("\\.", -1);
        if (parts.length < 1 || parts.length > 3) throw new IOException("Invalid entity engine version");
        final int[] version = new int[3];
        for (int index = 0; index < parts.length; index++) {
            if (!parts[index].matches("[0-9]{1,9}")) throw new IOException("Invalid entity engine version");
            version[index] = Integer.parseInt(parts[index]);
        }
        return version;
    }

    // Keep the original bytes, not a second parsed copy of every entity in the pack stack.
    // Versions compete inside one pack, then the winning descriptions inherit across packs in order.
    private synchronized List<EntityLayer> entitySources(final String identifier) throws IOException {
        if (this.entitySources == null) {
            final Map<String, List<EntityLayer>> sources = new LinkedHashMap<>();
            for (final Pack pack : this.packs) {
                final Map<String, List<byte[]>> local = new LinkedHashMap<>();
                for (final var entry : pack.files.entrySet()) {
                    if (!entry.getKey().startsWith("entity/") || !entry.getKey().endsWith(".json")) continue;
                    final JsonObject entity = json(entry.getValue()).getAsJsonObject("minecraft:client_entity");
                    if (entity == null) continue;
                    final String id = entity.getAsJsonObject("description").get("identifier").getAsString();
                    local.computeIfAbsent(id, _ -> new ArrayList<>()).add(entry.getValue());
                }
                local.forEach((id, files) -> sources.computeIfAbsent(id, _ -> new ArrayList<>())
                        .add(new EntityLayer(pack.name, files)));
            }
            this.entitySources = sources;
        }
        return this.entitySources.getOrDefault(identifier, List.of());
    }

    private record EntityLayer(String name, List<byte[]> files) {}

    JsonObject entity(final String identifier) throws IOException {
        final JsonObject cached = this.entities.get(identifier);
        if (cached != null) return cached.deepCopy();
        final JsonObject resolved = this.resolveEntity(identifier);
        this.entities.put(identifier, resolved);
        return resolved.deepCopy();
    }

    private JsonObject resolveEntity(final String identifier) throws IOException {
        try {
            JsonObject resolved = null;
            final int[] engineVersion = this.entityEngineVersion();
            for (final EntityLayer pack : this.entitySources(identifier)) {
                JsonObject local = null;
                int[] localVersion = null;
                boolean conflictingVersion = false;
                for (final byte[] file : pack.files) {
                    final JsonObject entity = json(file).getAsJsonObject("minecraft:client_entity");
                    final int[] version = engineVersion(entity.getAsJsonObject("description").get("min_engine_version"));
                    if (Arrays.compare(version, engineVersion) > 0) continue;
                    final int comparison = localVersion == null ? 1 : Arrays.compare(version, localVersion);
                    if (comparison < 0) continue;
                    if (comparison == 0) {
                        conflictingVersion |= !local.equals(entity);
                        continue;
                    }
                    local = entity;
                    localVersion = version;
                    conflictingVersion = false;
                }
                if (conflictingVersion) throw new IOException("Ambiguous client entity version in " + pack.name);
                if (local != null) {
                    // Cross the Gson boundary once per layer and share core's description inheritance.
                    final var lower = resolved == null ? null
                            : GsonTrees.toViaVersion(resolved.getAsJsonObject("description")).getAsJsonObject();
                    final var higher = GsonTrees.toViaVersion(local.getAsJsonObject("description")).getAsJsonObject();
                    final var description = EntityDefinitions.mergeDescriptions(lower, higher);
                    resolved = local.deepCopy();
                    resolved.add("description", GsonTrees.toMinecraft(description));
                }
            }
            if (resolved == null)
                throw new IOException("The client entity resource is missing: " + identifier);
            return resolved;
        } catch (RuntimeException invalid) {
            throw new IOException("Invalid client entity resource", invalid);
        }
    }

    Map<String, BedrockSoundEvent> soundDefinitions() {
        return this.sounds.events();
    }

    // Invalid overrides still mask lower events and count toward the catalog limit.
    private record SoundCatalog(Map<String, BedrockSoundEvent> events, Set<String> names) {}

    private SoundCatalog readSounds(final List<Pack> added) throws IOException {
        try {
            final Map<String, JsonObject> resolved = new LinkedHashMap<>();
            for (final Pack pack : added) {
                final byte[] bytes = pack.files.get("sounds/sound_definitions.json");
                if (bytes == null) continue;
                final JsonObject document = json(bytes);
                final JsonObject definitions =
                        document.has("sound_definitions")
                                ? document.getAsJsonObject("sound_definitions")
                                : document;
                for (final var entry : definitions.entrySet()) {
                    if (entry.getKey().equals("format_version")) continue;
                    // Keep a non-object definition as an event without fields instead of rejecting the catalog.
                    resolved.put(entry.getKey(), entry.getValue().isJsonObject()
                            ? entry.getValue().getAsJsonObject() : new JsonObject());
                }
                if (resolved.size() > 4096) throw new IOException("Too many sound definitions");
            }
            if (resolved.isEmpty() && this.inherited != null) return this.inherited.sounds;
            final Set<String> names = new HashSet<>(resolved.keySet());
            final Map<String, BedrockSoundEvent> sounds = new LinkedHashMap<>();
            if (this.inherited != null) {
                names.addAll(this.inherited.sounds.names());
                if (names.size() > 4096) throw new IOException("Too many sound definitions");
                sounds.putAll(this.inherited.sounds.events());
                resolved.keySet().forEach(sounds::remove);
            }
            for (final var entry : resolved.entrySet()) {
                try {
                    sounds.put(entry.getKey(), BedrockSoundEvent.read(entry.getValue()));
                } catch (final IOException invalid) {
                    // One event outside our bounds must not discard actor, equipment and UI graphs.
                    Logger.getLogger(BedrockResourceLibrary.class.getName()).log(Level.WARNING,
                            "Skipping invalid Bedrock sound event " + entry.getKey(), invalid);
                }
            }
            return new SoundCatalog(Map.copyOf(sounds), Set.copyOf(names));
        } catch (RuntimeException invalid) {
            throw new IOException("Invalid sound definition catalog", invalid);
        }
    }

    private static JsonObject format(final JsonObject document) {
        final JsonObject selected = new JsonObject();
        if (document.has("format_version"))
            selected.add("format_version", document.get("format_version").deepCopy());
        return selected;
    }

    private static void addModel(
            final Map<String, List<ModelSource>> models,
            final String identifier,
            final ModelSource source,
            final JsonObject document)
            throws IOException {
        if (!MODEL_IDENTIFIER.matcher(identifier).matches())
            throw new IOException("Invalid built-in model identifier");
        final List<ModelSource> definitions =
                models.computeIfAbsent(identifier, name -> new ArrayList<>());
        // An identical repeated definition is one model; differing ones make the identifier ambiguous.
        for (final ModelSource existing : definitions) {
            if (existing.select(parsedDocument(existing.bytes())).equals(document)) return;
        }
        definitions.add(source);
    }

    // The bytes are already in memory, so a size cap only drops content. SunRealms ships a 16 MB
    // models/blocks/merged_geometries.json that native loads, and one rejected file disables every pack.
    private static JsonObject json(final byte[] bytes) throws IOException {
        if (bytes == null) throw new IOException("Missing vanilla resource");
        try {
            return JsonParser.parseString(new String(bytes, StandardCharsets.UTF_8))
                    .getAsJsonObject();
        } catch (RuntimeException invalid) {
            throw new IOException("Invalid vanilla resource", invalid);
        }
    }

    private record DefinitionKey(String directory, String field) {}

    record Definition(JsonObject value, String formatVersion) {}

    private record Pack(String name, Map<String, byte[]> files) {}
}
