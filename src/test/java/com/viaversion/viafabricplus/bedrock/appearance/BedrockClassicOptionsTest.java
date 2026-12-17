package com.viaversion.viafabricplus.bedrock.appearance;

import static org.junit.jupiter.api.Assertions.*;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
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
    void mergesResolvedGeometryFlagsAfterSkinAliases() throws IOException {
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
        models.getAsJsonObject("geometry.selected:geometry.parent")
                .add("bones", new JsonArray());
        models.add("geometry.parent", JsonParser.parseString("{\"bones\":[]}").getAsJsonObject());
        final var model = BedrockClassicModel.read(models.toString(), "geometry.selected");
        final var merged = BedrockClassicOptions.read(skin, model);
        assertEquals("animation.player.move.arms.single", merged.animations().get("move.arms"));
        assertEquals("animation.player.riding.arms.zombie", merged.animations().get("riding.arms"));
        assertEquals("animation.player.holding.zombie", merged.animations().get("holding"));
        assertEquals("", merged.animations().get("bob"));
        assertEquals(Map.of("hide_armor", false), merged.rendering());
        assertEquals(BedrockClassicOptions.read(skin), BedrockClassicOptions.read(skin, null));
        assertEquals(
                merged,
                BedrockClassicOptions.read(
                        skin, BedrockClassicModel.read(model.geometry(), model.identifier())));
        final var malformed = JsonParser.parseString(model.geometry()).getAsJsonObject();
        malformed
                .getAsJsonArray("minecraft:geometry")
                .get(0)
                .getAsJsonObject()
                .addProperty("animationArmsDown", "true");
        assertThrows(
                IOException.class,
                () ->
                        BedrockClassicOptions.read(
                                skin,
                                BedrockClassicModel.read(
                                        malformed.toString(), model.identifier())));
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
            final var options =
                    BedrockClassicOptions.read(
                            new JsonObject(), model(row.getAsJsonObject("flags")));
            final var expected = new HashMap<String, String>();
            row.getAsJsonObject("animations")
                    .entrySet()
                    .forEach(entry -> expected.put(entry.getKey(), entry.getValue().getAsString()));
            assertEquals(expected, options.animations());
        }
        for (final var value : fixture.getAsJsonArray("merges")) {
            final var row = value.getAsJsonObject();
            final var skin = new JsonObject();
            skin.add("animations", row.get("skin_animations"));
            final var expected = new HashMap<String, String>();
            row.getAsJsonObject("animations")
                    .entrySet()
                    .forEach(entry -> expected.put(entry.getKey(), entry.getValue().getAsString()));
            assertEquals(
                    expected,
                    BedrockClassicOptions.read(skin, model(row.getAsJsonObject("flags")))
                            .animations());
        }
    }

    @Test
    @EnabledIfEnvironmentVariable(
            named = "STACKANVIL_CLASSIC_NATIVE_GEOMETRY_FLAGS",
            matches = ".+")
    void matchesIndependentNativeModernGeometryFlagsAndAliasPrecedence() throws Exception {
        final var fixture =
                JsonParser.parseString(
                                Files.readString(
                                        Path.of(
                                                System.getenv(
                                                        "STACKANVIL_CLASSIC_NATIVE_GEOMETRY_FLAGS"))))
                        .getAsJsonObject();
        for (final var value : fixture.getAsJsonArray("rows")) {
            final var row = value.getAsJsonObject();
            final var skin = new JsonObject();
            skin.add("animations", row.get("skin_animations"));
            final var expected = new HashMap<String, String>();
            row.getAsJsonObject("animations")
                    .entrySet()
                    .forEach(entry -> expected.put(entry.getKey(), entry.getValue().getAsString()));
            assertEquals(
                    expected,
                    BedrockClassicOptions.read(skin, model(row.getAsJsonObject("flags")))
                            .animations());
        }
    }

    private static BedrockClassicModel model(final JsonObject flags) throws IOException {
        final var document =
                JsonParser.parseString(
                                """
                                {"format_version":"1.12.0","minecraft:geometry":[{
                                  "description":{"identifier":"geometry.probe","texture_width":64,"texture_height":64},
                                  "bones":[]}]}
                                """)
                        .getAsJsonObject();
        final var selected = document.getAsJsonArray("minecraft:geometry").get(0).getAsJsonObject();
        flags.entrySet().forEach(entry -> selected.add(entry.getKey(), entry.getValue()));
        return BedrockClassicModel.read(document.toString(), "geometry.probe");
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
