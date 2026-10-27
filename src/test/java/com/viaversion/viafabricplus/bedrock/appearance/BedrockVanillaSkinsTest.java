package com.viaversion.viafabricplus.bedrock.appearance;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

final class BedrockVanillaSkinsTest {
    @Test
    void keepsPlayerEditsSeparateFromTheCachedNativePack() {
        final var image = BedrockVanillaSkins.image(false);
        final int original = image.getRGB(8, 8);
        image.setRGB(8, 8, ~original);
        assertEquals(original, BedrockVanillaSkins.image(false).getRGB(8, 8));
        final var geometry = BedrockVanillaSkins.geometry();
        final var expected = geometry.deepCopy();
        geometry.entrySet().clear();
        assertFalse(expected.isEmpty());
        assertEquals(expected, BedrockVanillaSkins.geometry());
    }
}
