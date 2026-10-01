package com.viaversion.viafabricplus.bedrock.appearance;

import static org.junit.jupiter.api.Assertions.*;

import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;
import com.viaversion.viafabricplus.bedrock.appearance.BedrockCharacterProfiles.AccountWardrobe;
import com.viaversion.viafabricplus.bedrock.appearance.BedrockCharacterProfiles.Category;
import com.viaversion.viafabricplus.bedrock.appearance.BedrockCharacterProfiles.ColorTarget;
import com.viaversion.viafabricplus.bedrock.appearance.BedrockCharacterProfiles.WardrobeItem;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

final class BedrockCharacterColorsTest {
    @Test
    void changesMouthAndFacialHairWithoutChangingOtherChannelsOrProfiles() throws Exception {
        for (final var category : List.of(Category.MOUTHS, Category.FACIAL_HAIRS)) {
            final var target = category.colorTargets().getFirst();
            final var wardrobe = wardrobe();
            final var item = item(category);
            final var original = wardrobe.slots().getFirst().profile().deepCopy();
            final var expected = original.deepCopy();
            final var colors =
                    expected.getAsJsonObject("personaCollection")
                            .getAsJsonArray("universalApp")
                            .get(category == Category.MOUTHS ? 1 : 2)
                            .getAsJsonObject()
                            .getAsJsonArray("col");
            final var color = target.palette().get(2);
            colors.set(target.channel(), new JsonPrimitive(color));
            final var request =
                    BedrockCharacterProfiles.colorChangeRequest(
                            wardrobe, 1, target, color, List.of(item));
            final var objects = request.getAsJsonArray("appearanceObjects");
            assertEquals(
                    expected,
                    objects.get(1).getAsJsonObject().getAsJsonObject("personaAppearance"));
            assertEquals(
                    wardrobe.settingsProfile(),
                    objects.get(0).getAsJsonObject().getAsJsonObject("personaAppearance"));
            assertEquals(original, wardrobe.slots().getFirst().profile());
        }
    }

    @Test
    void rejectsWrongPieceCategoriesAndColorsOutsideTheSelectedPalette() {
        final var wardrobe = wardrobe();
        assertThrows(
                IOException.class,
                () ->
                        BedrockCharacterProfiles.colorChangeRequest(
                                wardrobe,
                                1,
                                ColorTarget.MOUTH,
                                ColorTarget.MOUTH.palette().getFirst(),
                                List.of(item(Category.FACIAL_HAIRS))));
        assertThrows(
                IOException.class,
                () ->
                        BedrockCharacterProfiles.colorChangeRequest(
                                wardrobe,
                                1,
                                ColorTarget.FACIAL_HAIR,
                                ColorTarget.FACIAL_HAIR.palette().getFirst(),
                                List.of(item(Category.MOUTHS))));
        final var hairOnly =
                ColorTarget.HAIR.palette().stream()
                        .filter(color -> !ColorTarget.MOUTH.palette().contains(color))
                        .findFirst()
                        .orElseThrow();
        assertThrows(
                IOException.class,
                () ->
                        BedrockCharacterProfiles.colorChangeRequest(
                                wardrobe,
                                1,
                                ColorTarget.MOUTH,
                                hairOnly,
                                List.of(item(Category.MOUTHS))));
        wardrobe.slots()
                .getFirst()
                .profile()
                .getAsJsonObject("personaCollection")
                .getAsJsonArray("universalApp")
                .get(1)
                .getAsJsonObject()
                .getAsJsonArray("col")
                .remove(3);
        assertThrows(
                IOException.class,
                () ->
                        BedrockCharacterProfiles.colorChangeRequest(
                                wardrobe,
                                1,
                                ColorTarget.MOUTH,
                                ColorTarget.MOUTH.palette().getFirst(),
                                List.of(item(Category.MOUTHS))));
    }

    @Test
    @EnabledIfEnvironmentVariable(named = "STACKANVIL_PERSONA_PALETTES", matches = ".+")
    void matchesSwatchesExecutedFromTheTargetNativeClient() throws Exception {
        final var palettes =
                JsonParser.parseString(
                                Files.readString(
                                        Path.of(System.getenv("STACKANVIL_PERSONA_PALETTES"))))
                        .getAsJsonArray();
        final var targets =
                List.of(
                        ColorTarget.HAIR,
                        ColorTarget.IRIS,
                        ColorTarget.MOUTH,
                        ColorTarget.SCLERA,
                        ColorTarget.SKIN);
        final int[] indices = {0, 1, 2, 4, 5};
        for (int index = 0; index < targets.size(); index++) {
            final var nativeColors =
                    palettes
                            .get(indices[index])
                            .getAsJsonObject()
                            .getAsJsonArray("colors")
                            .asList()
                            .stream()
                            .map(color -> color.getAsJsonObject().get("argb").getAsString())
                            .toList();
            assertEquals(nativeColors, targets.get(index).palette());
        }
    }

    @Test
    @EnabledIfEnvironmentVariable(named = "STACKANVIL_PERSONA_CHANNELS", matches = ".+")
    void matchesChannelOrderExecutedFromTheTargetNativePicker() throws Exception {
        final var rows =
                JsonParser.parseString(
                                Files.readString(
                                        Path.of(System.getenv("STACKANVIL_PERSONA_CHANNELS"))))
                        .getAsJsonArray();
        for (final var element : rows) {
            final var row = element.getAsJsonObject();
            final var targets =
                    switch (row.get("pieceType").getAsInt()) {
                        case 3 -> List.of(ColorTarget.SKIN);
                        case 11 -> Category.FACIAL_HAIRS.colorTargets();
                        case 12 -> Category.MOUTHS.colorTargets();
                        case 13 -> Category.EYES.colorTargets();
                        case 14 -> Category.HAIRS.colorTargets();
                        default -> throw new AssertionError("Unknown native piece type");
                    };
            final var channels =
                    row.getAsJsonArray("channels").asList().stream()
                            .map(channel -> channel.getAsInt())
                            .toList();
            assertEquals(
                    channels,
                    targets.stream()
                            .map(target -> target == ColorTarget.SKIN ? 0 : target.channel())
                            .toList());
        }
    }

    private static WardrobeItem item(final Category category) {
        final var mouth = category == Category.MOUTHS;
        return new WardrobeItem(
                mouth ? "mouth" : "beard",
                "Piece",
                mouth ? "persona_mouth" : "persona_facial_hair",
                "",
                mouth ? "mouth" : "beard",
                true,
                false);
    }

    private static AccountWardrobe wardrobe() {
        final var profile =
                JsonParser.parseString(
                                """
                                {"version":"0.1.0","personaCollection":{"universalApp":[
                                  {"arm":"wide","cs_arm":"wide","skcol":"#ffb37b62","skin":false},
                                  {"id":"mouth","col":["#ff441600","#0","#ff45220e","#ffb37b62"]},
                                  {"id":"beard","col":["#ff441600","#0","#0","#ffb37b62"]},
                                  {"id":"/e"},{"id":"/e"},{"id":"/e"},{"id":"/e"}]}}
                                """)
                        .getAsJsonObject();
        final var settings =
                JsonParser.parseString(
                                """
                                {"version":"0.1.0","personaCollection":{"universalApp":[
                                  {"lastUsedPersonaSlot":"persona_profile_persona1","isPlatformLocked":false}]}}
                                """)
                        .getAsJsonObject();
        final var slot =
                new BedrockCharacterProfiles.Slot(
                        1, "wide", "#ffb37b62", List.of("mouth", "beard"), "hash", profile);
        return new AccountWardrobe(List.of(slot), 1, 1, settings);
    }
}
