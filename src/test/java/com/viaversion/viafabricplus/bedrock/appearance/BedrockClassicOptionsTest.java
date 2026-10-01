package com.viaversion.viafabricplus.bedrock.appearance;

import static org.junit.jupiter.api.Assertions.*;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

final class BedrockClassicOptionsTest {
    @Test
    void distinguishesMissingFlagsFromExplicitFalse() throws IOException {
        final var absent = BedrockClassicOptions.read(new JsonObject());
        final var explicit =
                BedrockClassicOptions.read(
                        JsonParser.parseString("{\"hide_armor\":false}").getAsJsonObject());
        assertEquals(BedrockClassicOptions.EMPTY, absent);
        assertEquals(Map.of("hide_armor", false), explicit.rendering());
        assertNotEquals(absent, explicit);
        assertEquals(explicit, BedrockClassicOptions.read(explicit.write()));
    }

    @Test
    void mergesSelectedLegacyFlagsAfterSkinAliasesAndIgnoresModernFlags() throws IOException {
        final JsonObject skin =
                JsonParser.parseString(
                                """
                                {"animations":{"move.arms":"animation.example.arms","bob":""},"hide_armor":false}
                                """)
                        .getAsJsonObject();
        final JsonObject models =
                JsonParser.parseString(
                                """
                                {"geometry.selected:geometry.parent":{"animationArmsOutFront":true,
                                  "animationSingleArmAnimation":true,"animationNoHeadBob":false},
                                 "geometry.other":{"animationNoHeadBob":true}}
                                """)
                        .getAsJsonObject();
        final var merged = BedrockClassicOptions.read(skin, models, "geometry.selected");
        assertEquals("animation.player.move.arms.single", merged.animations().get("move.arms"));
        assertEquals("animation.player.riding.arms.zombie", merged.animations().get("riding.arms"));
        assertEquals("animation.player.holding.zombie", merged.animations().get("holding"));
        assertEquals("", merged.animations().get("bob"));
        assertEquals(Map.of("hide_armor", false), merged.rendering());
        assertEquals(
                BedrockClassicOptions.read(skin),
                BedrockClassicOptions.read(skin, models, "geometry.absent"));
        models.add("minecraft:geometry", new com.google.gson.JsonArray());
        assertEquals(
                BedrockClassicOptions.read(skin),
                BedrockClassicOptions.read(skin, models, "geometry.selected"));
        models.remove("minecraft:geometry");
        models.getAsJsonObject("geometry.selected:geometry.parent")
                .addProperty("animationArmsDown", "true");
        assertThrows(
                IOException.class,
                () -> BedrockClassicOptions.read(skin, models, "geometry.selected"));
    }

    @Test
    @EnabledIfEnvironmentVariable(named = "STACKANVIL_CLASSIC_GEOMETRY_ALIASES", matches = ".+")
    void matchesIndependentNativeLegacyFlagExecution() throws Exception {
        final var fixture =
                JsonParser.parseString(
                                Files.readString(
                                        Path.of(
                                                System.getenv(
                                                        "STACKANVIL_CLASSIC_GEOMETRY_ALIASES"))))
                        .getAsJsonObject();
        for (final var value : fixture.getAsJsonArray("rows")) {
            final var row = value.getAsJsonObject();
            final var models = new JsonObject();
            models.add("geometry.probe", row.get("flags"));
            final var options =
                    BedrockClassicOptions.read(new JsonObject(), models, "geometry.probe");
            final var expected = new java.util.HashMap<String, String>();
            row.getAsJsonObject("animations")
                    .entrySet()
                    .forEach(entry -> expected.put(entry.getKey(), entry.getValue().getAsString()));
            assertEquals(expected, options.animations());
        }
        for (final var value : fixture.getAsJsonArray("merges")) {
            final var row = value.getAsJsonObject();
            final var models = new JsonObject();
            models.add("geometry.probe", row.get("flags"));
            final var skin = new JsonObject();
            skin.add("animations", row.get("skin_animations"));
            final var expected = new java.util.HashMap<String, String>();
            row.getAsJsonObject("animations")
                    .entrySet()
                    .forEach(entry -> expected.put(entry.getKey(), entry.getValue().getAsString()));
            assertEquals(
                    expected,
                    BedrockClassicOptions.read(skin, models, "geometry.probe").animations());
        }
    }

    @Test
    void rejectsMalformedAliasesAndFlags() {
        for (final String data :
                new String[] {
                    "{\"animations\":[]}", "{\"animations\":{\"move.arms\":true}}",
                            "{\"animations\":{\"move.arms\":{}}}",
                    "{\"animations\":{\"move.arms\":\"textures/not-an-animation\"}}",
                            "{\"hide_armor\":\"false\"}", "{\"enable_attachables\":null}"
                }) {
            assertThrows(
                    IOException.class,
                    () ->
                            BedrockClassicOptions.read(
                                    JsonParser.parseString(data).getAsJsonObject()));
        }
        final JsonObject aliases = new JsonObject(), definition = new JsonObject();
        for (int index = 0; index < 129; index++)
            aliases.addProperty("move" + index, "animation.player.move.arms");
        definition.add("animations", aliases);
        assertThrows(IOException.class, () -> BedrockClassicOptions.read(definition));
    }
}
