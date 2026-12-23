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

import net.pistonmaster.cubeconverter.resource.ActorDefinitions;
import com.google.gson.JsonObject;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.raphimc.viabedrock.api.resourcepack.BaseGameVersion;
import net.raphimc.viabedrock.api.resourcepack.NativeActorLibrary;
import net.raphimc.viabedrock.api.resourcepack.ResourcePack;
import net.raphimc.viabedrock.api.resourcepack.content.InMemoryContent;
import net.raphimc.viabedrock.protocol.storage.ResourcePackStorage;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

final class BedrockActorDependenciesTest {
    @Test
    void sharesTheLicensedPayloadAcrossCachedVisualAndActorSelections() throws Exception {
        final byte[] texture = new byte[2 * 1024 * 1024];
        final var builtin = BedrockResourceLibrary.read(Map.of(
                "library/vanilla/textures/entity/probe.png", texture));
        final var packs = builtin.resourcePacks();
        assertSame(packs, builtin.resourcePacks());
        assertSame(texture, packs.getFirst().content().get("textures/entity/probe.png"));
        final var layers = builtin.actorLayers();
        assertSame(layers, builtin.actorLayers());
        assertSame(texture, layers.getFirst().resources().get("textures/entity/probe.png"));
        assertThrows(UnsupportedOperationException.class, () -> layers.getFirst().resources().clear());
    }

    @Test
    void selectsBuiltinVisualPacksOnlyOnceAndRetainsServerOverrides() throws Exception {
        final byte[] texture = new byte[1024];
        final var builtin = BedrockResourceLibrary.read(Map.of(
                "library/vanilla/textures/entity/probe.png", texture,
                "library/vanilla/entity/probe.json", bytes("""
                {"minecraft:client_entity":{"description":{"identifier":"test:probe",
                  "textures":{"default":"textures/entity/probe","retained":"textures/entity/probe"}}}}
                """)));
        final var content = new InMemoryContent();
        content.putString("manifest.json", "{\"format_version\":2,\"header\":{\"name\":\"test\",\"uuid\":\""
                + UUID.randomUUID() + "\",\"version\":[1,0,0]}}");
        final byte[] override = new byte[] {17};
        content.put("textures/entity/probe.png", override);
        content.putString("entity/probe.json", """
                {"minecraft:client_entity":{"description":{"identifier":"test:probe",
                  "textures":{"default":"textures/entity/server"}}}}
                """);
        final var server = new ResourcePack(content);
        final var accepted = new ResourcePackStorage(List.of(server), builtin.resourcePacks());
        final var dependencies = BedrockActorDependencies.resolve(builtin, accepted);
        final var layers = dependencies.layers();
        assertEquals(accepted.getPackStackBottomToTop().size(), layers.size());
        assertEquals(1, layers.stream().filter(layer -> layer.resources().get("textures/entity/probe.png") == texture).count());
        final var highest = layers.getLast();
        assertTrue(highest.server());
        assertSame(override, highest.resources().get("textures/entity/probe.png"));
        assertSame(override, dependencies.library().file("textures/entity/probe.png"));
        final var textures = dependencies.library().entity("test:probe").getAsJsonObject("description").getAsJsonObject("textures");
        assertEquals("textures/entity/server", textures.get("default").getAsString());
        assertEquals("textures/entity/probe", textures.get("retained").getAsString());
    }

    @Test
    void copiedBuiltinVanillaPacksDoNotSelectLegacyClientEntities() throws Exception {
        // Over a proxy, the accepted archive carries copies of the bundled vanilla packs. A copied vanilla_trial
        // manifest (min_engine_version 1.2.6) on top must not turn the 1.26.10 horse back into horse_v2.
        final var builtin = BedrockResourceLibrary.read(Map.of(
                "library/vanilla/entity/current.json", bytes(versionedEntity("1.17.10", 3)),
                "library/vanilla/entity/legacy.json", bytes(versionedEntity("1.2.6", 2))));
        final var trial = bytes("{\"format_version\":2,\"header\":{\"name\":\"vanilla_trial\",\"uuid\":\"" + UUID.randomUUID()
                + "\",\"version\":[1,0,0],\"min_engine_version\":[1,2,6]}}");
        final var copied = ResourcePackStorage.nativeActors(List.of(
                new NativeActorLibrary.Layer(false, Map.of("manifest.json", trial))), BaseGameVersion.CURRENT);
        assertEquals(3, scale(BedrockActorDependencies.resolve(builtin, copied).library().entity("test:versioned")));
        final var server = ResourcePackStorage.nativeActors(List.of(
                new NativeActorLibrary.Layer(true, Map.of("manifest.json", trial))), BaseGameVersion.CURRENT);
        assertEquals(2, scale(BedrockActorDependencies.resolve(builtin, server).library().entity("test:versioned")));
    }

    private static String versionedEntity(final String version, final int scale) {
        return "{\"minecraft:client_entity\":{\"description\":{\"identifier\":\"test:versioned\",\"min_engine_version\":\""
                + version + "\",\"scripts\":{\"scale\":" + scale + "}}}}";
    }

    private static int scale(final JsonObject entity) {
        return entity.getAsJsonObject("description").getAsJsonObject("scripts").get("scale").getAsInt();
    }

    @Test
    void sharesParsedInheritedDefinitionsAndReplacesOnlyHigherIdentifiers() throws Exception {
        final var builtin = BedrockResourceLibrary.read(Map.of(
                "library/vanilla/animations/probe.json", bytes("""
                {"format_version":"1.10.0","animations":{
                  "animation.retained":{"loop":true},"animation.replaced":{"loop":false}}}
                """)));
        final var definitions = builtin.definitions(ActorDefinitions.ANIMATIONS);
        assertSame(definitions, builtin.definitions(ActorDefinitions.ANIMATIONS));
        final var accepted = BedrockResourceLibrary.withServerPacks(builtin, List.of(Map.of(
                "animations/server.json", bytes("""
                {"format_version":"1.26.0","animations":{"animation.replaced":{"loop":true}}}
                """))));
        final var inherited = accepted.definitions(ActorDefinitions.ANIMATIONS);
        assertSame(inherited, accepted.definitions(ActorDefinitions.ANIMATIONS));
        assertSame(definitions.get("animation.retained"), inherited.get("animation.retained"));
        assertNotSame(definitions.get("animation.replaced"), inherited.get("animation.replaced"));
        assertTrue(inherited.get("animation.replaced").value().get("loop").getAsBoolean());
        assertFalse(definitions.get("animation.replaced").value().get("loop").getAsBoolean());
        assertThrows(UnsupportedOperationException.class, () -> inherited.clear());
    }

    @Test
    void sharesParsedNativeBuffersWithoutCachingDifferentAcceptedDocuments() throws Exception {
        final byte[] nativeBytes = bytes("""
                {"animations":{"animation.probe":{"loop":true}}}
                """);
        final var builtin = BedrockResourceLibrary.read(Map.of("library/vanilla/animations/probe.json", nativeBytes));
        final var nativeDocument = builtin.document("animations/probe.json", nativeBytes);
        assertSame(nativeDocument, builtin.document("animations/probe.json", nativeBytes.clone()));
        final var acceptedBytes = bytes("""
                {"animations":{"animation.probe":{"loop":false}}}
                """);
        final var accepted = builtin.document("animations/probe.json", acceptedBytes);
        assertNotSame(nativeDocument, accepted);
        assertFalse(accepted.getAsJsonObject("animations").getAsJsonObject("animation.probe").get("loop").getAsBoolean());
        assertTrue(nativeDocument.getAsJsonObject("animations").getAsJsonObject("animation.probe").get("loop").getAsBoolean());
        assertNotSame(accepted, builtin.document("animations/probe.json", acceptedBytes));
        assertSame(nativeDocument.getAsJsonObject("animations").getAsJsonObject("animation.probe"),
                builtin.definitions(ActorDefinitions.ANIMATIONS).get("animation.probe").value());
    }

    private static byte[] bytes(final String json) { return json.getBytes(StandardCharsets.UTF_8); }
}
