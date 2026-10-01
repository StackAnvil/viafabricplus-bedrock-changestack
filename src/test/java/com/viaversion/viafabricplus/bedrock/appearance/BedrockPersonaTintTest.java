package com.viaversion.viafabricplus.bedrock.appearance;

import static org.junit.jupiter.api.Assertions.*;

import com.google.gson.JsonObject;

import org.junit.jupiter.api.Test;

import java.awt.image.BufferedImage;

final class BedrockPersonaTintTest {
    @Test
    void matchesNativeChannelTransferAndWeightedMasks() {
        final int[] authored = {0xFFCC9966, 0xFF406080, 0xFFF0F0E0, 0xFFFF7040};
        final int[] selected = {0xFF5A3480, 0xFF362011, 0xFFEFEFEA, 0xFFB37B62};
        // Numeric reference results from the target build's pixel compositor.
        final int[][] cases = {
            {0x00000000, 0xC386664C}, {0x00FF0000, 0xC348284E},
            {0x0000FF00, 0xC3674021}, {0x000000FF, 0xC3826752},
            {0xFF000000, 0xC3635E5B}, {0x80406080, 0xC36E5249},
            {0xFFFFFFFF, 0xC3694B48}, {0x00808000, 0xC3533441}
        };
        for (final int[] test : cases)
            assertEquals(
                    test[1],
                    BedrockPersonaTint.blend(0x60402010, 0xA0B09070, test[0], authored, selected));
        assertEquals(
                0x60402010,
                BedrockPersonaTint.blend(0x60402010, 0x00B09070, 0xFFFFFFFF, authored, selected));
        assertEquals(
                BedrockPersonaTint.blend(0x60402010, 0xA0B09070, 0, authored, selected),
                BedrockPersonaTint.blend(0x60402010, 0xA0B09070, 0xFFFFFFFF, authored, new int[4]));
    }

    @Test
    void composesTranslucentHairOverTintedSkin() {
        // Reference output from Bedrock 1.26.51.1's pixel compositor.
        assertEquals(
                0xFF98583D,
                BedrockPersonaTint.blend(
                        0xFFAF745B,
                        0x99A03C12,
                        0x00FF0000,
                        new int[] {0xFF6D3923, 0, 0, 0},
                        new int[] {0xFF6D3923, 0, 0, 0xFFB37D62}));
    }

    @Test
    void bindsArgbRecipeColorsAndUsesSkinToneForEyelids() throws Exception {
        final JsonObject metadata = new JsonObject(),
                authored = new JsonObject(),
                defaults = new JsonObject();
        metadata.addProperty("piece_type", "persona_eyes");
        authored.addProperty("r_color", "#CC9966");
        authored.addProperty("a_color", "#FF7040");
        defaults.addProperty("r_color", "#406080");
        metadata.add("tint_base_color", authored);
        metadata.add("tint_color", defaults);
        final var texture =
                new BedrockPersonaSources.Texture(
                        new JsonObject(),
                        metadata,
                        new BufferedImage(1, 1, BufferedImage.TYPE_INT_ARGB),
                        null,
                        1);
        final var slot =
                BedrockPersonaProfileTest.starterSlot(BedrockCharacterProfiles.Starter.STEVE);
        final JsonObject recipe = new JsonObject();
        final var colors = new com.google.gson.JsonArray();
        for (final String color : new String[] {"#805A3480", "#0", "#EFEFEA", "#0"})
            colors.add(color);
        recipe.add("col", colors);
        final var palette = BedrockPersonaTint.palette(texture, slot, recipe);
        assertArrayEquals(new int[] {0xFFCC9966, 0, 0, 0xFFFF7040}, palette.authored());
        assertArrayEquals(
                new int[] {
                    0x805A3480,
                    0,
                    0xFFEFEFEA,
                    (int) Long.parseLong(slot.skinColor().substring(1), 16)
                },
                palette.selected());
        colors.remove(3);
        assertThrows(
                java.io.IOException.class, () -> BedrockPersonaTint.palette(texture, slot, recipe));
    }
}
