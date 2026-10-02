package com.viaversion.viafabricplus.bedrock.appearance;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.*;

final class BedrockParticleEventsTest {
    @Test
    @EnabledIfEnvironmentVariable(named = "STACKANVIL_PARTICLE_REFERENCE", matches = ".+")
    void matchesNativeTimelineBoundariesAndGraphDrawOrder() throws Exception {
        final JsonObject fixture = fixture("native-particle-events-result.json");
        final List<BedrockParticleLifetimeEvents.Timed> times = new ArrayList<>();
        for (int index = 0; index < fixture.getAsJsonArray("times").size(); index++)
            times.add(new BedrockParticleLifetimeEvents.Timed(fixture.getAsJsonArray("times").get(index).getAsLong(), List.of(Integer.toString(index + 1))));
        final var lifetime = new BedrockParticleLifetimeEvents(List.of(), List.of(), List.copyOf(times));
        for (final var entry : fixture.getAsJsonArray("timeline")) {
            final var row = entry.getAsJsonObject();
            final List<Integer> actual = new ArrayList<>(), expected = new ArrayList<>();
            lifetime.advance(row.get("previous").getAsLong(), row.get("current").getAsLong(),
                    names -> names.forEach(name -> actual.add(Integer.parseInt(name))));
            for (final var event : row.getAsJsonArray("events")) expected.add(event.getAsJsonObject().get("id").getAsInt());
            assertEquals(expected, actual);
        }
        final var graph = BedrockParticleEvents.read(json("""
                {"run":{"expression":"v.trace=999;",
                  "sequence":[{"sequence":[{"expression":"v.trace=v.trace*10+2;"}],
                     "randomize":[{"weight":1,"expression":"v.trace=v.trace*10+3;"},
                                  {"weight":3,"expression":"v.trace=v.trace*10+4;"}]},
                              {"expression":"v.trace=v.trace*10+1;"}],
                  "randomize":[{"weight":0,"expression":"v.trace=v.trace*10+3;"},
                               {"weight":2,"expression":"v.trace=v.trace*10+4;"}]}}
                """));
        for (final var entry : fixture.getAsJsonArray("graph")) {
            final var row = entry.getAsJsonObject();
            final var draws = row.getAsJsonArray("draws");
            final var random = new Random() {
                int index;
                @Override public float nextFloat() { return draws.get(this.index++).getAsFloat(); }
            };
            final var environment = new BedrockMolang();
            graph.run(List.of("run"), environment, random, new Vector3f(), new Vector3f(), _ -> fail(), _ -> fail());
            int expected = 0;
            for (final var event : row.getAsJsonArray("trace"))
                if (event.getAsJsonObject().has("expression")) expected = expected * 10 + event.getAsJsonObject().get("expression").getAsInt();
            assertEquals(expected, environment.evaluate(BedrockMolang.Program.parse(JsonParser.parseString("\"v.trace\""), 0), 0));
        }
    }

    @Test
    @EnabledIfEnvironmentVariable(named = "STACKANVIL_PARTICLE_REFERENCE", matches = ".+")
    void matchesNativeManualCapacityConversion() throws Exception {
        for (final var entry : fixture("native-manual-capacity-result.json").getAsJsonArray("cases")) {
            final var row = entry.getAsJsonObject();
            final String input = row.get("value").getAsString();
            final float value = switch (input) {
                case "inf" -> Float.POSITIVE_INFINITY;
                case "-inf" -> Float.NEGATIVE_INFINITY;
                case "nan" -> Float.NaN;
                default -> Float.parseFloat(input);
            };
            assertEquals(row.get("capacity").getAsInt(), BedrockParticleEffect.manualCapacity(value));
        }
    }

    @Test
    void emitsImmediatelyAndReevaluatesCapacityWithoutAutomaticBirths() throws Exception {
        final var document = manual();
        components(document).add("minecraft:emitter_rate_manual", json("{\"max_particles\":\"v.limit\"}"));
        final var environment = new BedrockMolang();
        final var emitter = BedrockParticleEffect.read(document).emitter(environment, new Random(2), Vec3.ZERO);
        environment.variable("limit", 1);
        assertTrue(emitter.emit(new Vector3f(1, 2, 3), new Vector3f(4, 5, 6), 10));
        assertEquals(new Vector3f(1, 2, 3), emitter.visuals().getFirst().position());
        assertFalse(emitter.emit(new Vector3f(), new Vector3f(), 10));
        environment.variable("limit", 2);
        assertTrue(emitter.emit(new Vector3f(), new Vector3f(), 10));
        emitter.advance(50_000_000, 10, null, (x, y, z) -> List.of());
        assertEquals(2, emitter.size());
        assertEquals(new Vector3f(1.2F, 2.25F, 3.3F), emitter.visuals().getFirst().position());
        assertFalse(emitter.emit(new Vector3f(), new Vector3f(), 0));
    }

    @Test
    void carriesParticlePositionAndVelocityThroughBirthTimelineAndDeath() throws Exception {
        final var document = manual();
        document.getAsJsonObject("particle_effect").add("events", json("""
                {"birth":{"particle_effect":{"effect":"test:child","type":"particle"}},
                 "step":{"particle_effect":{"effect":"test:child","type":"particle_with_velocity","pre_effect_expression":"v.child=7;"}},
                 "death":{"particle_effect":{"effect":"test:child","type":"emitter"}}}
                """));
        components(document).add("minecraft:particle_lifetime_events", json("""
                {"creation_event":"birth", "expiration_event":["death"], "timeline":{"0":"step","0.05":"step"}}
                """));
        components(document).add("minecraft:particle_lifetime_expression", json("{\"max_lifetime\":0.05}"));
        final var emitter = BedrockParticleEffect.read(document).emitter(new BedrockMolang(), new Random(2), Vec3.ZERO);
        assertTrue(emitter.emit(new Vector3f(1, 2, 3), new Vector3f(4, 5, 6), 10));
        final var birth = emitter.drainEvents().stream().map(action -> assertInstanceOf(BedrockParticleEvents.Request.class, action)).toList();
        assertEquals(1, birth.size());
        assertEquals(new Vector3f(1, 2, 3), birth.getFirst().position());
        assertEquals(new Vector3f(), birth.getFirst().velocity());
        emitter.advance(50_000_000, 10, null, (x, y, z) -> List.of());
        final var first = emitter.drainEvents().stream().map(action -> assertInstanceOf(BedrockParticleEvents.Request.class, action)).toList();
        assertEquals(1, first.size());
        assertEquals(new Vector3f(4, 5, 6), first.getFirst().velocity());
        assertEquals(new Vector3f(1.2F, 2.25F, 3.3F), first.getFirst().position());
        emitter.advance(1, 10, null, (x, y, z) -> List.of());
        final var last = emitter.drainEvents().stream().map(action -> assertInstanceOf(BedrockParticleEvents.Request.class, action)).toList();
        assertEquals(2, last.size());
        assertEquals(BedrockParticleEvents.Kind.PARTICLE_WITH_VELOCITY, last.getFirst().spawn().kind());
        assertEquals(BedrockParticleEvents.Kind.EMITTER, last.getLast().spawn().kind());
        assertEquals(0, emitter.size());
        assertTrue(emitter.drainEvents().isEmpty());
        final var child = new BedrockMolang();
        child.evaluate(first.getFirst().spawn().initialization(), 0);
        assertEquals(7, child.evaluate(BedrockMolang.Program.parse(JsonParser.parseString("\"v.child\""), 0), 0));
    }

    @Test
    @EnabledIfEnvironmentVariable(named = "STACKANVIL_PARTICLE_REFERENCE", matches = ".+")
    void playsTheTargetLavaSmokeTimelineWithManualSmokeParticles() throws Exception {
        final Path root = Path.of(System.getenv("STACKANVIL_PARTICLE_REFERENCE"), "decoded-particles");
        final var lava = BedrockParticleEffect.read(JsonParser.parseString(Files.readString(root.resolve("lava_particle.json"))).getAsJsonObject())
                .emitter(new BedrockMolang(), new Random(4), Vec3.ZERO);
        final var smoke = BedrockParticleEffect.read(JsonParser.parseString(Files.readString(root.resolve("basic_smoke.json"))).getAsJsonObject())
                .emitter(new BedrockMolang(), new Random(5), Vec3.ZERO);
        lava.advance(50_000_000, 100, null, (x, y, z) -> List.of());
        final var requests = lava.drainEvents().stream().map(action -> assertInstanceOf(BedrockParticleEvents.Request.class, action)).toList();
        assertEquals(2, requests.size());
        for (final var request : requests) {
            assertEquals(BedrockParticleEvents.Kind.PARTICLE_WITH_VELOCITY, request.spawn().kind());
            assertTrue(smoke.emit(request.position(), request.velocity(), 100));
        }
        assertEquals(2, smoke.size());
        assertEquals(requests.getFirst().position(), smoke.visuals().getFirst().position());
    }

    @Test
    void boundsRepeatedEventsAcrossParticlesInAnEmitterUpdate() throws Exception {
        final var document = manual();
        document.getAsJsonObject("particle_effect").add("events", json("""
                {"birth":{"sequence":[{"particle_effect":{"effect":"test:child","type":"particle"}},
                                       {"particle_effect":{"effect":"test:child","type":"particle"}}]}}
                """));
        components(document).add("minecraft:particle_lifetime_events", json("{\"creation_event\":\"birth\"}"));
        components(document).add("minecraft:emitter_rate_manual", json("{\"max_particles\":2000}"));
        final var emitter = BedrockParticleEffect.read(document).emitter(new BedrockMolang(), new Random(2), Vec3.ZERO);
        for (int index = 0; index < 1000; index++) assertTrue(emitter.emit(new Vector3f(), new Vector3f(), 2000));
        assertEquals(682, emitter.drainEvents().size());
        emitter.advance(0, 2000, null, (x, y, z) -> List.of());
        assertTrue(emitter.emit(new Vector3f(), new Vector3f(), 2000));
        assertEquals(2, emitter.drainEvents().size());
    }

    @Test
    void rejectsMalformedActionsAndBoundsRecursiveInput() throws Exception {
        assertThrows(IOException.class, () -> BedrockParticleEvents.read(json("{\"run\":{\"sound_effect\":{\"event_name\":[]}}}")));
        assertThrows(IOException.class, () -> BedrockParticleEvents.read(json("{\"run\":{\"randomize\":[{\"weight\":-1}]}}")));
        JsonObject node = new JsonObject();
        for (int index = 0; index < 18; index++) {
            final var array = new com.google.gson.JsonArray(); array.add(node);
            node = new JsonObject(); node.add("sequence", array);
        }
        final var events = new JsonObject(); events.add("run", node);
        assertThrows(IOException.class, () -> BedrockParticleEvents.read(events));
    }

    private static JsonObject fixture(final String name) throws IOException {
        return JsonParser.parseString(Files.readString(Path.of(System.getenv("STACKANVIL_PARTICLE_REFERENCE"), name))).getAsJsonObject();
    }
    private static JsonObject manual() {
        return json("""
                {"particle_effect":{"description":{"basic_render_parameters":{"material":"particles_alpha","texture":"textures/particle/test"}},
                  "components":{"minecraft:emitter_rate_manual":{"max_particles":100},
                    "minecraft:particle_lifetime_expression":{"max_lifetime":10},
                    "minecraft:particle_motion_dynamic":{},"minecraft:particle_appearance_billboard":{}}}}
                """);
    }
    private static JsonObject components(final JsonObject document) { return document.getAsJsonObject("particle_effect").getAsJsonObject("components"); }
    private static JsonObject json(final String text) { return JsonParser.parseString(text).getAsJsonObject(); }
}
